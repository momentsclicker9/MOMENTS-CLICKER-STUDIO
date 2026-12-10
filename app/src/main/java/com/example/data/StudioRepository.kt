package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val REPO_TAG = "StudioRepository"
const val BOOTSTRAPPED_ADMIN_EMAIL = "debjitd2@gmail.com"
const val ADMIN_BROADCAST_UID = "ADMIN_BROADCAST"

class StudioRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        createConfiguredFirestore(context.applicationContext)
    )

    companion object {
        private val USERNAME_REGEX = Regex("^[a-z0-9_]{3,30}$")
        private val ISO_DATE_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")

        @Volatile
        private var cachedFirestore: FirebaseFirestore? = null

        fun createConfiguredFirestore(context: Context): FirebaseFirestore {
            cachedFirestore?.let { return it }
            return synchronized(this) {
                cachedFirestore?.let { return it }
                val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
                val instance = FirebaseFirestore.getInstance(databaseId)
                runCatching {
                    val settings = FirebaseFirestoreSettings.Builder()
                        .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                        .build()
                    instance.firestoreSettings = settings
                }
                cachedFirestore = instance
                instance
            }
        }

        fun normalizeUsername(raw: String): String =
            raw.trim().lowercase().replace(Regex("[^a-z0-9_]"), "")

        fun isValidUsernameFormat(username: String): Boolean =
            USERNAME_REGEX.matches(username)

        fun isValidIsoDate(date: String): Boolean =
            ISO_DATE_REGEX.matches(date)
    }

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    fun isCurrentUserBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    // --- SESSION & PROFILE OBSERVATION ---

    fun observeUserProfile(uid: String): Flow<StudioUser?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            StudioUser::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeIsAdminRegistry(uid: String): Flow<Boolean> = flow {
        if (uid.isBlank()) {
            emit(false)
            return@flow
        }
        val path = "admins/$uid"
        emitAll(
            db.collection("admins").document(uid)
                .snapshots()
                .map { it.exists() }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun registerUserProfile(
        fullName: String,
        phone: String,
        specialties: List<String>,
        asAdmin: Boolean
    ): Result<StudioUser> {
        val trimmedName = fullName.trim()
        val trimmedPhone = phone.trim()
        val cleanRoles = specialties
            .map { it.trim() }
            .filter { it.length in 2..60 }
            .distinct()
            .take(12)
        val roleSummary = cleanRoles.joinToString(", ").take(200)

        if (trimmedName.length !in 2..100) {
            return Result.failure(IllegalArgumentException("Full name must be between 2 and 100 characters."))
        }
        if (trimmedPhone.length !in 7..20) {
            return Result.failure(IllegalArgumentException("Mobile number must be between 7 and 20 characters."))
        }
        if (cleanRoles.isEmpty() || roleSummary.length !in 2..200) {
            return Result.failure(IllegalArgumentException("Please select at least one studio role."))
        }

        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Sign in with Google before completing registration."))
        val uid = user.uid
        val email = (user.email ?: "").take(254)
        val path = "users/$uid"

        return try {
            val role = if (asAdmin) UserRole.ADMIN.name else UserRole.STAFF.name
            val status = if (asAdmin) UserStatus.APPROVED.name else UserStatus.PENDING.name

            val batch = db.batch()
            val userRef = db.collection("users").document(uid)
            val userPayload = mapOf(
                "uid" to uid,
                "fullName" to trimmedName,
                "username" to "",
                "email" to email,
                "phone" to trimmedPhone,
                "role" to role,
                "specialty" to roleSummary,
                "specialties" to cleanRoles,
                "upiId" to "",
                "upiQrBase64" to "",
                "status" to status,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(userRef, userPayload)

            if (asAdmin) {
                val adminRef = db.collection("admins").document(uid)
                batch.set(
                    adminRef,
                    mapOf(
                        "uid" to uid,
                        "email" to email,
                        "grantedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val notifRef = db.collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "recipientUid" to ADMIN_BROADCAST_UID,
                        "recipientRole" to UserRole.ADMIN.name,
                        "actorUid" to uid,
                        "actorName" to trimmedName,
                        "type" to NotificationType.NEW_STAFF_SIGNUP.name,
                        "title" to "New Staff Sign-Up",
                        "message" to "$trimmedName registered as $roleSummary. Tap Team to approve access.",
                        "relatedEventId" to "",
                        "relatedBookingId" to "",
                        "readStatus" to "UNREAD",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            val created = StudioUser(
                id = uid,
                uid = uid,
                fullName = trimmedName,
                username = "",
                email = email,
                phone = trimmedPhone,
                role = role,
                specialty = roleSummary,
                specialties = cleanRoles,
                upiId = "",
                upiQrBase64 = "",
                status = status
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOwnProfile(
        fullName: String,
        phone: String,
        specialties: List<String>
    ): Result<Unit> {
        val trimmedName = fullName.trim()
        val trimmedPhone = phone.trim()
        val cleanRoles = specialties
            .map { it.trim() }
            .filter { it.length in 2..60 }
            .distinct()
            .take(12)
        val roleSummary = cleanRoles.joinToString(", ").take(200)
        if (trimmedName.length !in 2..100) return Result.failure(IllegalArgumentException("Full name must be 2–100 characters."))
        if (trimmedPhone.length !in 7..20) return Result.failure(IllegalArgumentException("Phone must be 7–20 characters."))
        if (cleanRoles.isEmpty() || roleSummary.length !in 2..200) return Result.failure(IllegalArgumentException("Select at least one role."))

        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "fullName" to trimmedName,
                    "phone" to trimmedPhone,
                    "specialty" to roleSummary,
                    "specialties" to cleanRoles,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOwnPaymentDetails(
        upiId: String,
        upiQrBase64: String
    ): Result<Unit> {
        val cleanUpi = upiId.trim()
        if (cleanUpi.length > 100) return Result.failure(IllegalArgumentException("UPI ID cannot exceed 100 characters."))
        if (upiQrBase64.length > 250_000) return Result.failure(IllegalArgumentException("QR image is too large. Please pick a smaller image."))

        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "upiId" to cleanUpi,
                    "upiQrBase64" to upiQrBase64,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN REAL-TIME STREAMS ---

    fun observeAllUsers(): Flow<List<StudioUser>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudioUser::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.fullName.lowercase() }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAllClients(): Flow<List<Client>> = flow {
        val uid = requireUserId()
        val path = "clients"
        emitAll(
            db.collection("clients")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Client::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.fullName.lowercase() }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAllBookings(): Flow<List<Booking>> = flow {
        val uid = requireUserId()
        val path = "bookings"
        emitAll(
            db.collection("bookings")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Booking::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAllEvents(): Flow<List<ShootEvent>> = flow {
        val uid = requireUserId()
        val path = "events"
        emitAll(
            db.collection("events")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ShootEvent::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<ShootEvent> { it.eventDate }.thenBy { it.startTime })
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAllAssignments(): Flow<List<StaffAssignment>> = flow {
        val uid = requireUserId()
        val path = "assignments"
        emitAll(
            db.collection("assignments")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StaffAssignment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<StaffAssignment> { it.eventDate }.thenBy { it.reportingTime })
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAdminNotifications(): Flow<List<StudioNotification>> = flow {
        val uid = requireUserId()
        val path = "notifications"
        emitAll(
            db.collection("notifications")
                .whereEqualTo("recipientRole", UserRole.ADMIN.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudioNotification::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    // --- STAFF SCOPED REAL-TIME STREAMS ---

    fun observeStaffAssignments(staffUid: String): Flow<List<StaffAssignment>> = flow {
        val uid = requireUserId()
        check(uid == staffUid) { "Staff stream must match authenticated UID." }
        val path = "assignments"
        emitAll(
            db.collection("assignments")
                .whereEqualTo("staffUid", staffUid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StaffAssignment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<StaffAssignment> { it.eventDate }.thenBy { it.reportingTime })
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeStaffNotifications(staffUid: String): Flow<List<StudioNotification>> = flow {
        val uid = requireUserId()
        check(uid == staffUid) { "Notification stream must match authenticated UID." }
        val path = "notifications"
        emitAll(
            db.collection("notifications")
                .whereEqualTo("recipientUid", staffUid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudioNotification::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    // --- DIRECT MESSAGES & PAYMENTS STREAMS ---

    fun observeAllMessages(): Flow<List<StudioMessage>> = flow {
        val uid = requireUserId()
        val path = "messages"
        emitAll(
            db.collection("messages")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudioMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeStaffMessages(staffUid: String): Flow<List<StudioMessage>> = flow {
        val uid = requireUserId()
        check(uid == staffUid) { "Message stream must match authenticated UID." }
        val path = "messages"
        emitAll(
            db.collection("messages")
                .whereEqualTo("staffUid", staffUid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudioMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAllPayments(): Flow<List<StaffPayment>> = flow {
        val uid = requireUserId()
        val path = "payments"
        emitAll(
            db.collection("payments")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StaffPayment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeStaffPayments(staffUid: String): Flow<List<StaffPayment>> = flow {
        val uid = requireUserId()
        check(uid == staffUid) { "Payments stream must match authenticated UID." }
        val path = "payments"
        emitAll(
            db.collection("payments")
                .whereEqualTo("staffUid", staffUid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StaffPayment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    // --- ADMIN TEAM CONTROLS ---

    suspend fun approveStaffMember(
        staffUser: StudioUser,
        adminName: String
    ): Result<Unit> {
        val path = "users/${staffUser.uid}"
        return try {
            val adminUid = requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("users").document(staffUser.uid),
                mapOf(
                    "status" to UserStatus.APPROVED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val notifRef = db.collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "recipientUid" to staffUser.uid,
                    "recipientRole" to UserRole.STAFF.name,
                    "actorUid" to adminUid,
                    "actorName" to adminName.ifBlank { "Studio Admin" }.take(100),
                    "type" to NotificationType.ACCOUNT_APPROVED.name,
                    "title" to "Account Approved",
                    "message" to "Welcome to Moments Clicker Studio! Your account is active and ready for shoot assignments.",
                    "relatedEventId" to "",
                    "relatedBookingId" to "",
                    "readStatus" to "UNREAD",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStaffStatus(
        targetUid: String,
        newStatus: UserStatus,
        adminName: String = "Studio Admin"
    ): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            val adminUid = requireUserId()
            require(targetUid.isNotBlank()) { "Target user ID required." }
            val batch = db.batch()
            batch.update(
                db.collection("users").document(targetUid),
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (newStatus == UserStatus.APPROVED) {
                val notifRef = db.collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "recipientUid" to targetUid,
                        "recipientRole" to UserRole.STAFF.name,
                        "actorUid" to adminUid,
                        "actorName" to adminName.ifBlank { "Studio Admin" }.take(100),
                        "type" to NotificationType.ACCOUNT_APPROVED.name,
                        "title" to "Account Reactivated",
                        "message" to "Your Moments Clicker crew account is active again.",
                        "relatedEventId" to "",
                        "relatedBookingId" to "",
                        "readStatus" to "UNREAD",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectAndRemovePendingStaff(staffUser: StudioUser): Result<Unit> {
        val path = "users/${staffUser.uid}"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.delete(db.collection("users").document(staffUser.uid))
            if (staffUser.username.isNotBlank()) {
                batch.delete(db.collection("usernames").document(staffUser.username))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStaffSpecialties(
        targetUid: String,
        specialties: List<String>,
        adminName: String = "Studio Admin"
    ): Result<Unit> {
        val cleanRoles = specialties
            .map { it.trim() }
            .filter { it.length in 2..60 }
            .distinct()
            .take(12)
        val roleSummary = cleanRoles.joinToString(", ").take(200)
        if (cleanRoles.isEmpty() || roleSummary.length !in 2..200) {
            return Result.failure(IllegalArgumentException("Select at least one role."))
        }
        val path = "users/$targetUid"
        return try {
            val adminUid = requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("users").document(targetUid),
                mapOf(
                    "specialty" to roleSummary,
                    "specialties" to cleanRoles,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (targetUid != adminUid) {
                val notifRef = db.collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "recipientUid" to targetUid,
                        "recipientRole" to UserRole.STAFF.name,
                        "actorUid" to adminUid,
                        "actorName" to adminName.ifBlank { "Studio Admin" }.take(100),
                        "type" to NotificationType.SHIFT_UPDATED.name,
                        "title" to "Your Studio Roles Updated",
                        "message" to "${adminName.ifBlank { "Studio Admin" }} updated your roles to: $roleSummary.",
                        "relatedEventId" to "",
                        "relatedBookingId" to "",
                        "readStatus" to "UNREAD",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun promoteToAdmin(targetUser: StudioUser): Result<Unit> {
        val path = "admins/${targetUser.uid}"
        return try {
            val adminUid = requireUserId()
            val batch = db.batch()
            batch.set(
                db.collection("admins").document(targetUser.uid),
                mapOf(
                    "uid" to targetUser.uid,
                    "email" to targetUser.email.take(254),
                    "grantedBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(targetUser.uid),
                mapOf(
                    "role" to UserRole.ADMIN.name,
                    "status" to UserStatus.APPROVED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- CLIENT CRM CRUD ---

    suspend fun saveClient(
        clientId: String?,
        fullName: String,
        whatsappPhone: String,
        altPhone: String,
        city: String,
        notes: String
    ): Result<String> {
        val name = fullName.trim()
        val phone = whatsappPhone.trim()
        val alt = altPhone.trim()
        val cleanCity = city.trim()
        val cleanNotes = notes.trim()

        if (name.length !in 2..100) return Result.failure(IllegalArgumentException("Client name must be 2–100 characters."))
        if (phone.length !in 7..20) return Result.failure(IllegalArgumentException("WhatsApp number must be 7–20 characters."))
        if (alt.length > 20) return Result.failure(IllegalArgumentException("Alternate phone cannot exceed 20 characters."))
        if (cleanCity.length > 100) return Result.failure(IllegalArgumentException("City cannot exceed 100 characters."))
        if (cleanNotes.length > 1000) return Result.failure(IllegalArgumentException("Notes cannot exceed 1000 characters."))

        var path = "clients"
        return try {
            val adminUid = requireUserId()
            if (clientId.isNullOrBlank()) {
                val docRef = db.collection("clients").document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "fullName" to name,
                        "whatsappPhone" to phone,
                        "altPhone" to alt,
                        "city" to cleanCity,
                        "notes" to cleanNotes,
                        "createdBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(docRef.id)
            } else {
                val docRef = db.collection("clients").document(clientId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "fullName" to name,
                        "whatsappPhone" to phone,
                        "altPhone" to alt,
                        "city" to cleanCity,
                        "notes" to cleanNotes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(clientId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (clientId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun importClientsBatch(
        candidates: List<ClientImportCandidate>
    ): Result<Int> {
        val valid = candidates.mapNotNull { c ->
            val name = c.fullName.trim().take(100)
            val phone = c.whatsappPhone.trim().take(20)
            val alt = c.altPhone.trim().take(20)
            val city = c.city.trim().take(100)
            val notes = c.notes.trim().take(1000)
            if (name.length in 2..100 && phone.length in 7..20) {
                ClientImportCandidate(name, phone, alt, city, notes)
            } else {
                null
            }
        }
        if (valid.isEmpty()) {
            return Result.failure(IllegalArgumentException("No valid client rows to import."))
        }

        val path = "clients"
        return try {
            val adminUid = requireUserId()
            var imported = 0
            valid.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { client ->
                    val docRef = db.collection("clients").document()
                    batch.set(
                        docRef,
                        mapOf(
                            "fullName" to client.fullName,
                            "whatsappPhone" to client.whatsappPhone,
                            "altPhone" to client.altPhone,
                            "city" to client.city,
                            "notes" to client.notes,
                            "createdBy" to adminUid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
                imported += chunk.size
            }
            Result.success(imported)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteClient(clientId: String): Result<Unit> {
        val path = "clients/$clientId"
        return try {
            requireUserId()
            require(clientId.isNotBlank())
            db.collection("clients").document(clientId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- MULTI-DAY BOOKINGS & SHOOT EVENTS ---

    suspend fun createMultiDayBooking(
        client: Client,
        title: String,
        status: BookingStatus,
        notes: String,
        eventDrafts: List<EventDraft>,
        adminName: String = "Studio Admin"
    ): Result<String> {
        val cleanTitle = title.trim()
        val cleanNotes = notes.trim()
        if (cleanTitle.length !in 2..120) return Result.failure(IllegalArgumentException("Booking title must be 2–120 characters."))
        if (cleanNotes.length > 1000) return Result.failure(IllegalArgumentException("Notes cannot exceed 1000 characters."))
        if (eventDrafts.isEmpty()) return Result.failure(IllegalArgumentException("Add at least one event date to the booking."))

        for (draft in eventDrafts) {
            validateEventDraft(draft)?.let { return Result.failure(IllegalArgumentException(it)) }
            for (crew in draft.crewDrafts) {
                val cleanRoles = crew.dutyRoles.map { it.trim() }.filter { it.length in 2..60 }.distinct().take(10)
                val summary = cleanRoles.joinToString(", ").take(200)
                if (cleanRoles.isEmpty() || summary.length !in 2..200) {
                    return Result.failure(IllegalArgumentException("Select at least one role for ${crew.staff.fullName}."))
                }
                if (crew.reportingTime.trim().length !in 1..20) {
                    return Result.failure(IllegalArgumentException("Reporting time for ${crew.staff.fullName} is required."))
                }
            }
        }

        var path = "bookings"
        return try {
            val adminUid = requireUserId()
            val batch = db.batch()
            val bookingRef = db.collection("bookings").document()
            path = bookingRef.path

            batch.set(
                bookingRef,
                mapOf(
                    "clientId" to client.id,
                    "clientName" to client.fullName.take(100),
                    "clientPhone" to client.whatsappPhone.take(20),
                    "title" to cleanTitle,
                    "status" to status.name,
                    "notes" to cleanNotes,
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            eventDrafts.forEach { draft ->
                val eventRef = db.collection("events").document()
                val cleanEventName = draft.eventName.trim()
                val cleanEventDate = draft.eventDate.trim()
                val cleanStart = draft.startTime.trim()
                val cleanEnd = draft.endTime.trim()
                val cleanVenue = draft.venueName.trim()
                val cleanMaps = draft.mapsUrl.trim()
                val cleanEventNotes = draft.notes.trim()

                batch.set(
                    eventRef,
                    mapOf(
                        "bookingId" to bookingRef.id,
                        "clientId" to client.id,
                        "clientName" to client.fullName.take(100),
                        "bookingTitle" to cleanTitle,
                        "bookingStatus" to status.name,
                        "eventName" to cleanEventName,
                        "eventDate" to cleanEventDate,
                        "startTime" to cleanStart,
                        "endTime" to cleanEnd,
                        "venueName" to cleanVenue,
                        "mapsUrl" to cleanMaps,
                        "notes" to cleanEventNotes,
                        "createdBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val uniqueCrew = draft.crewDrafts.distinctBy { it.staff.uid }
                uniqueCrew.forEach { crewDraft ->
                    val staff = crewDraft.staff
                    val cleanRoles = crewDraft.dutyRoles.map { it.trim() }.filter { it.length in 2..60 }.distinct().take(10)
                    val roleSummary = cleanRoles.joinToString(", ").take(200)
                    val cleanReportTime = crewDraft.reportingTime.trim().ifBlank { cleanStart }
                    val coCrewNames = uniqueCrew
                        .filter { it.staff.uid != staff.uid }
                        .map { "${it.staff.fullName} (${it.rolesSummary()})" }
                        .take(15)

                    val assignRef = db.collection("assignments").document()
                    batch.set(
                        assignRef,
                        mapOf(
                            "eventId" to eventRef.id,
                            "bookingId" to bookingRef.id,
                            "staffUid" to staff.uid,
                            "staffName" to staff.fullName.take(100),
                            "staffUsername" to staff.username.take(30),
                            "staffPhone" to staff.phone.take(20),
                            "dutyRole" to roleSummary,
                            "dutyRoles" to cleanRoles,
                            "reportingTime" to cleanReportTime,
                            "eventDate" to cleanEventDate,
                            "startTime" to cleanStart,
                            "endTime" to cleanEnd,
                            "eventName" to cleanEventName,
                            "clientName" to client.fullName.take(100),
                            "venueName" to cleanVenue,
                            "mapsUrl" to cleanMaps,
                            "notes" to cleanEventNotes.take(1000),
                            "coCrewNames" to coCrewNames,
                            "ackStatus" to AckStatus.PENDING.name,
                            "assignedBy" to adminUid,
                            "assignedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )

                    val notifRef = db.collection("notifications").document()
                    batch.set(
                        notifRef,
                        mapOf(
                            "recipientUid" to staff.uid,
                            "recipientRole" to UserRole.STAFF.name,
                            "actorUid" to adminUid,
                            "actorName" to adminName.ifBlank { "Studio Admin" }.take(100),
                            "type" to NotificationType.SHIFT_ASSIGNED.name,
                            "title" to "New Shoot Assigned",
                            "message" to "New Shoot Assigned ($roleSummary): $cleanEventName (${client.fullName}) on $cleanEventDate at $cleanReportTime, Venue: $cleanVenue.",
                            "relatedEventId" to eventRef.id,
                            "relatedBookingId" to bookingRef.id,
                            "readStatus" to "UNREAD",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            batch.commit().await()
            Result.success(bookingRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAssignmentRoles(
        assignment: StaffAssignment,
        newDutyRoles: List<String>,
        newReportingTime: String,
        adminName: String = "Studio Admin"
    ): Result<Unit> {
        val cleanRoles = newDutyRoles.map { it.trim() }.filter { it.length in 2..60 }.distinct().take(10)
        val roleSummary = cleanRoles.joinToString(", ").take(200)
        val cleanTime = newReportingTime.trim()
        if (cleanRoles.isEmpty() || roleSummary.length !in 2..200) {
            return Result.failure(IllegalArgumentException("Select at least one role."))
        }
        if (cleanTime.length !in 1..20) return Result.failure(IllegalArgumentException("Reporting time is required."))

        val path = "assignments/${assignment.id}"
        return try {
            val adminUid = requireUserId()
            val eventAssignmentsSnap = db.collection("assignments")
                .whereEqualTo("eventId", assignment.eventId)
                .get()
                .await()
            val eventAssignments = eventAssignmentsSnap.toObjects(
                StaffAssignment::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )

            val batch = db.batch()
            batch.update(
                db.collection("assignments").document(assignment.id),
                mapOf(
                    "dutyRole" to roleSummary,
                    "dutyRoles" to cleanRoles,
                    "reportingTime" to cleanTime,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            eventAssignments.filter { it.id != assignment.id }.forEach { other ->
                val updatedCoCrew = eventAssignments
                    .filter { it.id != other.id }
                    .map { item ->
                        val role = if (item.id == assignment.id) roleSummary else item.dutyRolesDisplay()
                        "${item.staffName} ($role)"
                    }
                    .take(15)
                batch.update(
                    db.collection("assignments").document(other.id),
                    mapOf(
                        "coCrewNames" to updatedCoCrew,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (assignment.staffUid.isNotBlank()) {
                val notifRef = db.collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "recipientUid" to assignment.staffUid,
                        "recipientRole" to UserRole.STAFF.name,
                        "actorUid" to adminUid,
                        "actorName" to adminName.ifBlank { "Studio Admin" }.take(100),
                        "type" to NotificationType.SHIFT_UPDATED.name,
                        "title" to "Shift Role Updated",
                        "message" to "Updated for ${assignment.eventName} (${assignment.eventDate}): Role(s) set to $roleSummary, report at $cleanTime.",
                        "relatedEventId" to assignment.eventId,
                        "relatedBookingId" to assignment.bookingId,
                        "readStatus" to "UNREAD",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBookingStatus(bookingId: String, newStatus: BookingStatus): Result<Unit> {
        val path = "bookings/$bookingId"
        return try {
            requireUserId()
            require(bookingId.isNotBlank())
            val childEvents = db.collection("events")
                .whereEqualTo("bookingId", bookingId)
                .get()
                .await()

            val batch = db.batch()
            batch.update(
                db.collection("bookings").document(bookingId),
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            childEvents.documents.forEach { doc ->
                batch.update(
                    doc.reference,
                    mapOf(
                        "bookingStatus" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addEventToBooking(booking: Booking, draft: EventDraft): Result<String> {
        validateEventDraft(draft)?.let { return Result.failure(IllegalArgumentException(it)) }
        var path = "events"
        return try {
            val adminUid = requireUserId()
            val eventRef = db.collection("events").document()
            path = eventRef.path
            eventRef.set(
                mapOf(
                    "bookingId" to booking.id,
                    "clientId" to booking.clientId,
                    "clientName" to booking.clientName,
                    "bookingTitle" to booking.title,
                    "bookingStatus" to booking.status,
                    "eventName" to draft.eventName.trim(),
                    "eventDate" to draft.eventDate.trim(),
                    "startTime" to draft.startTime.trim(),
                    "endTime" to draft.endTime.trim(),
                    "venueName" to draft.venueName.trim(),
                    "mapsUrl" to draft.mapsUrl.trim(),
                    "notes" to draft.notes.trim(),
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(eventRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateEvent(
        event: ShootEvent,
        draft: EventDraft,
        adminName: String
    ): Result<Unit> {
        validateEventDraft(draft)?.let { return Result.failure(IllegalArgumentException(it)) }
        val path = "events/${event.id}"
        return try {
            val adminUid = requireUserId()
            val existingAssignments = db.collection("assignments")
                .whereEqualTo("eventId", event.id)
                .get()
                .await()

            val batch = db.batch()
            batch.update(
                db.collection("events").document(event.id),
                mapOf(
                    "eventName" to draft.eventName.trim(),
                    "eventDate" to draft.eventDate.trim(),
                    "startTime" to draft.startTime.trim(),
                    "endTime" to draft.endTime.trim(),
                    "venueName" to draft.venueName.trim(),
                    "mapsUrl" to draft.mapsUrl.trim(),
                    "notes" to draft.notes.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            existingAssignments.documents.forEach { doc ->
                val staffUid = doc.getString("staffUid").orEmpty()
                batch.update(
                    doc.reference,
                    mapOf(
                        "eventName" to draft.eventName.trim(),
                        "eventDate" to draft.eventDate.trim(),
                        "startTime" to draft.startTime.trim(),
                        "endTime" to draft.endTime.trim(),
                        "venueName" to draft.venueName.trim(),
                        "mapsUrl" to draft.mapsUrl.trim(),
                        "notes" to draft.notes.trim(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (staffUid.isNotBlank()) {
                    val notifRef = db.collection("notifications").document()
                    batch.set(
                        notifRef,
                        mapOf(
                            "recipientUid" to staffUid,
                            "recipientRole" to UserRole.STAFF.name,
                            "actorUid" to adminUid,
                            "actorName" to adminName.ifBlank { "Studio Admin" }.take(100),
                            "type" to NotificationType.SHIFT_UPDATED.name,
                            "title" to "Shoot Schedule Updated",
                            "message" to "Updated: ${draft.eventName.trim()} on ${draft.eventDate.trim()} at ${draft.venueName.trim()}.",
                            "relatedEventId" to event.id,
                            "relatedBookingId" to event.bookingId,
                            "readStatus" to "UNREAD",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBookingCascade(bookingId: String): Result<Unit> {
        val path = "bookings/$bookingId"
        return try {
            requireUserId()
            val events = db.collection("events").whereEqualTo("bookingId", bookingId).get().await()
            val assignments = db.collection("assignments").whereEqualTo("bookingId", bookingId).get().await()
            val batch = db.batch()
            assignments.documents.forEach { batch.delete(it.reference) }
            events.documents.forEach { batch.delete(it.reference) }
            batch.delete(db.collection("bookings").document(bookingId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- STAFF SHIFT ASSIGNMENT & DOUBLE-BOOKING CONFLICT CHECK ---

    suspend fun checkStaffConflicts(staffUid: String, eventDate: String, excludeEventId: String = ""): Result<List<StaffAssignment>> {
        val path = "assignments"
        return try {
            requireUserId()
            val snap = db.collection("assignments")
                .whereEqualTo("staffUid", staffUid)
                .whereEqualTo("eventDate", eventDate)
                .get()
                .await()
            val conflicts = snap.toObjects(
                StaffAssignment::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).filter { it.eventId != excludeEventId }
            Result.success(conflicts)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun assignStaffToEvent(
        event: ShootEvent,
        staff: StudioUser,
        dutyRoles: List<String>,
        reportingTime: String,
        notes: String,
        adminName: String
    ): Result<String> {
        val cleanRoles = dutyRoles.map { it.trim() }.filter { it.length in 2..60 }.distinct().take(10)
        val roleSummary = cleanRoles.joinToString(", ").take(200)
        val cleanTime = reportingTime.trim()
        val cleanNotes = notes.trim()
        if (cleanRoles.isEmpty() || roleSummary.length !in 2..200) {
            return Result.failure(IllegalArgumentException("Select at least one role for this shift."))
        }
        if (cleanTime.length !in 1..20) return Result.failure(IllegalArgumentException("Reporting time is required."))
        if (cleanNotes.length > 1000) return Result.failure(IllegalArgumentException("Shift notes cannot exceed 1000 characters."))

        var path = "assignments"
        return try {
            val adminUid = requireUserId()
            val existingForEventSnap = db.collection("assignments")
                .whereEqualTo("eventId", event.id)
                .get()
                .await()
            val existingForEvent = existingForEventSnap.toObjects(
                StaffAssignment::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            if (existingForEvent.any { it.staffUid == staff.uid }) {
                return Result.failure(IllegalStateException("${staff.fullName} is already assigned to this event."))
            }

            val allCrewNames = (existingForEvent.map { "${it.staffName} (${it.dutyRolesDisplay()})" } +
                "${staff.fullName} ($roleSummary)").take(15)

            val batch = db.batch()
            val assignRef = db.collection("assignments").document()
            path = assignRef.path

            val coCrewForNew = existingForEvent.map { "${it.staffName} (${it.dutyRolesDisplay()})" }.take(15)
            batch.set(
                assignRef,
                mapOf(
                    "eventId" to event.id,
                    "bookingId" to event.bookingId,
                    "staffUid" to staff.uid,
                    "staffName" to staff.fullName.take(100),
                    "staffUsername" to staff.username.take(30),
                    "staffPhone" to staff.phone.take(20),
                    "dutyRole" to roleSummary,
                    "dutyRoles" to cleanRoles,
                    "reportingTime" to cleanTime,
                    "eventDate" to event.eventDate,
                    "startTime" to event.startTime,
                    "endTime" to event.endTime,
                    "eventName" to event.eventName,
                    "clientName" to event.clientName,
                    "venueName" to event.venueName,
                    "mapsUrl" to event.mapsUrl,
                    "notes" to cleanNotes.ifBlank { event.notes }.take(1000),
                    "coCrewNames" to coCrewForNew,
                    "ackStatus" to AckStatus.PENDING.name,
                    "assignedBy" to adminUid,
                    "assignedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Sync coCrewNames onto existing co-crew assignments on the same event
            existingForEvent.forEach { other ->
                val othersList = allCrewNames.filterNot { it.startsWith("${other.staffName} (") }.take(15)
                batch.update(
                    db.collection("assignments").document(other.id),
                    mapOf(
                        "coCrewNames" to othersList,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Real-time alert for assigned staff member
            val notifRef = db.collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "recipientUid" to staff.uid,
                    "recipientRole" to UserRole.STAFF.name,
                    "actorUid" to adminUid,
                    "actorName" to adminName.ifBlank { "Studio Admin" }.take(100),
                    "type" to NotificationType.SHIFT_ASSIGNED.name,
                    "title" to "New Shoot Assigned",
                    "message" to "New Shoot Assigned ($roleSummary): ${event.eventName} (${event.clientName}) on ${event.eventDate} at $cleanTime, Venue: ${event.venueName}. Open My Dates to confirm.",
                    "relatedEventId" to event.id,
                    "relatedBookingId" to event.bookingId,
                    "readStatus" to "UNREAD",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(assignRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeStaffAssignment(
        assignment: StaffAssignment,
        adminName: String
    ): Result<Unit> {
        val path = "assignments/${assignment.id}"
        return try {
            val adminUid = requireUserId()
            val remainingSnap = db.collection("assignments")
                .whereEqualTo("eventId", assignment.eventId)
                .get()
                .await()
            val remaining = remainingSnap.toObjects(
                StaffAssignment::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).filter { it.id != assignment.id }

            val batch = db.batch()
            batch.delete(db.collection("assignments").document(assignment.id))

            remaining.forEach { other ->
                val coCrew = remaining
                    .filter { it.id != other.id }
                    .map { "${it.staffName} (${it.dutyRole})" }
                    .take(15)
                batch.update(
                    db.collection("assignments").document(other.id),
                    mapOf(
                        "coCrewNames" to coCrew,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val notifRef = db.collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "recipientUid" to assignment.staffUid,
                    "recipientRole" to UserRole.STAFF.name,
                    "actorUid" to adminUid,
                    "actorName" to adminName.ifBlank { "Studio Admin" }.take(100),
                    "type" to NotificationType.SHIFT_CANCELLED.name,
                    "title" to "Schedule Update",
                    "message" to "Schedule Update: You have been removed from ${assignment.eventName} on ${assignment.eventDate}.",
                    "relatedEventId" to assignment.eventId,
                    "relatedBookingId" to assignment.bookingId,
                    "readStatus" to "UNREAD",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- STAFF SHIFT CONFIRMATION ---

    suspend fun confirmStaffShift(
        assignment: StaffAssignment,
        staffName: String
    ): Result<Unit> {
        val path = "assignments/${assignment.id}"
        return try {
            val uid = requireUserId()
            check(uid == assignment.staffUid) { "You can only confirm your own assigned shift." }
            val batch = db.batch()
            batch.update(
                db.collection("assignments").document(assignment.id),
                mapOf(
                    "ackStatus" to AckStatus.CONFIRMED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val notifRef = db.collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "recipientUid" to ADMIN_BROADCAST_UID,
                    "recipientRole" to UserRole.ADMIN.name,
                    "actorUid" to uid,
                    "actorName" to staffName.ifBlank { assignment.staffName }.take(100),
                    "type" to NotificationType.SHIFT_CONFIRMED.name,
                    "title" to "Shift Confirmed",
                    "message" to "${staffName.ifBlank { assignment.staffName }} confirmed availability for ${assignment.eventName} (${assignment.clientName}) on ${assignment.eventDate}.",
                    "relatedEventId" to assignment.eventId,
                    "relatedBookingId" to assignment.bookingId,
                    "readStatus" to "UNREAD",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId).update(
                mapOf("readStatus" to "READ")
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(notifications: List<StudioNotification>): Result<Unit> {
        val unread = notifications.filter { it.unread() }
        if (unread.isEmpty()) return Result.success(Unit)
        return try {
            requireUserId()
            val batch = db.batch()
            unread.take(100).forEach { notif ->
                batch.update(
                    db.collection("notifications").document(notif.id),
                    mapOf("readStatus" to "READ")
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications")
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            require(notificationId.isNotBlank())
            db.collection("notifications").document(notificationId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllNotifications(notifications: List<StudioNotification>): Result<Unit> {
        if (notifications.isEmpty()) return Result.success(Unit)
        return try {
            requireUserId()
            notifications.chunked(200).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { notif ->
                    batch.delete(db.collection("notifications").document(notif.id))
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "notifications")
            Result.failure(e)
        }
    }

    // --- DIRECT IN-APP MESSAGING (ADMIN <-> STAFF) ---

    suspend fun sendDirectMessage(
        staffUid: String,
        staffName: String,
        senderName: String,
        senderRole: UserRole,
        body: String
    ): Result<String> {
        val cleanBody = body.trim()
        if (cleanBody.length !in 1..1000) {
            return Result.failure(IllegalArgumentException("Message must be between 1 and 1000 characters."))
        }
        var path = "messages"
        return try {
            val senderUid = requireUserId()
            val cleanSenderName = senderName.ifBlank {
                if (senderRole == UserRole.ADMIN) "Studio Admin" else staffName
            }.take(100)
            val batch = db.batch()
            val msgRef = db.collection("messages").document()
            path = msgRef.path
            batch.set(
                msgRef,
                mapOf(
                    "staffUid" to staffUid,
                    "staffName" to staffName.ifBlank { "Crew Member" }.take(100),
                    "senderUid" to senderUid,
                    "senderName" to cleanSenderName,
                    "senderRole" to senderRole.name,
                    "body" to cleanBody,
                    "readStatus" to "UNREAD",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            val notifRef = db.collection("notifications").document()
            val isFromAdmin = senderRole == UserRole.ADMIN
            batch.set(
                notifRef,
                mapOf(
                    "recipientUid" to if (isFromAdmin) staffUid else ADMIN_BROADCAST_UID,
                    "recipientRole" to if (isFromAdmin) UserRole.STAFF.name else UserRole.ADMIN.name,
                    "actorUid" to senderUid,
                    "actorName" to cleanSenderName,
                    "type" to NotificationType.DIRECT_MESSAGE.name,
                    "title" to if (isFromAdmin) "Message from $cleanSenderName" else "Reply from $cleanSenderName",
                    "message" to cleanBody.take(400),
                    "relatedEventId" to "",
                    "relatedBookingId" to "",
                    "readStatus" to "UNREAD",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markThreadMessagesRead(
        messages: List<StudioMessage>,
        readerRole: UserRole
    ): Result<Unit> {
        val toMark = messages.filter {
            it.readStatus == "UNREAD" && it.senderRole != readerRole.name
        }
        if (toMark.isEmpty()) return Result.success(Unit)
        return try {
            requireUserId()
            val batch = db.batch()
            toMark.take(100).forEach { msg ->
                batch.update(
                    db.collection("messages").document(msg.id),
                    mapOf("readStatus" to "READ")
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "messages")
            Result.failure(e)
        }
    }

    // --- STAFF PAYMENTS LEDGER ---

    suspend fun recordStaffPayment(
        staff: StudioUser,
        amountInr: Double,
        shootTitle: String,
        note: String,
        referenceId: String,
        status: PaymentStatus,
        adminName: String
    ): Result<String> {
        if (amountInr <= 0.0 || amountInr > 10_000_000.0) {
            return Result.failure(IllegalArgumentException("Enter a valid payment amount in ₹."))
        }
        val cleanShoot = shootTitle.trim().take(120)
        val cleanNote = note.trim().take(300)
        val cleanRef = referenceId.trim().take(100)
        val cleanAdminName = adminName.ifBlank { "Studio Admin" }.take(100)

        var path = "payments"
        return try {
            val adminUid = requireUserId()
            val batch = db.batch()
            val paymentRef = db.collection("payments").document()
            path = paymentRef.path
            batch.set(
                paymentRef,
                mapOf(
                    "staffUid" to staff.uid,
                    "staffName" to staff.fullName.take(100),
                    "staffUpiId" to staff.upiId.take(100),
                    "amountInr" to amountInr,
                    "shootTitle" to cleanShoot,
                    "note" to cleanNote,
                    "referenceId" to cleanRef,
                    "status" to status.name,
                    "paidByUid" to adminUid,
                    "paidByName" to cleanAdminName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val notifRef = db.collection("notifications").document()
            val amountLabel = "₹${amountInr.toInt()}"
            val summaryTitle = if (status == PaymentStatus.PAID) "Payment Sent: $amountLabel" else "Payment Scheduled: $amountLabel"
            val summaryMsg = buildString {
                append(if (status == PaymentStatus.PAID) "$cleanAdminName marked $amountLabel as PAID" else "$cleanAdminName logged a pending payout of $amountLabel")
                if (cleanShoot.isNotBlank()) append(" for $cleanShoot")
                if (cleanRef.isNotBlank()) append(" (Ref: $cleanRef)")
                append(".")
            }.take(400)

            batch.set(
                notifRef,
                mapOf(
                    "recipientUid" to staff.uid,
                    "recipientRole" to UserRole.STAFF.name,
                    "actorUid" to adminUid,
                    "actorName" to cleanAdminName,
                    "type" to NotificationType.PAYMENT_RECEIVED.name,
                    "title" to summaryTitle,
                    "message" to summaryMsg,
                    "relatedEventId" to "",
                    "relatedBookingId" to "",
                    "readStatus" to "UNREAD",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(paymentRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markPaymentPaid(
        payment: StaffPayment,
        referenceId: String,
        adminName: String
    ): Result<Unit> {
        val cleanRef = referenceId.trim().take(100)
        val cleanAdminName = adminName.ifBlank { "Studio Admin" }.take(100)
        val path = "payments/${payment.id}"
        return try {
            val adminUid = requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("payments").document(payment.id),
                mapOf(
                    "status" to PaymentStatus.PAID.name,
                    "referenceId" to cleanRef.ifBlank { payment.referenceId },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val notifRef = db.collection("notifications").document()
            val amountLabel = "₹${payment.amountInr.toInt()}"
            batch.set(
                notifRef,
                mapOf(
                    "recipientUid" to payment.staffUid,
                    "recipientRole" to UserRole.STAFF.name,
                    "actorUid" to adminUid,
                    "actorName" to cleanAdminName,
                    "type" to NotificationType.PAYMENT_RECEIVED.name,
                    "title" to "Payment Paid: $amountLabel",
                    "message" to buildString {
                        append("$cleanAdminName completed your payout of $amountLabel")
                        if (payment.shootTitle.isNotBlank()) append(" for ${payment.shootTitle}")
                        if (cleanRef.isNotBlank()) append(" (Ref: $cleanRef)")
                        append(".")
                    }.take(400),
                    "relatedEventId" to "",
                    "relatedBookingId" to "",
                    "readStatus" to "UNREAD",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- STUDIO DETAILS PROFILE ---

    fun observeStudioProfile(): Flow<StudioProfile> = flow {
        val uid = requireUserId()
        val path = "studioProfile/main"
        emitAll(
            db.collection("studioProfile")
                .document("main")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            StudioProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: StudioProfile()
                    } else {
                        StudioProfile()
                    }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.GET, path, uid)
                    emit(StudioProfile())
                }
        )
    }

    suspend fun saveStudioProfile(
        studioName: String,
        phoneNumbers: List<String>,
        email: String,
        address: String,
        qrCodeBase64: String
    ): Result<Unit> {
        val cleanName = studioName.trim()
        val cleanPhones = phoneNumbers
            .map { it.trim().take(24) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(6)
        val cleanEmail = email.trim().take(254)
        val cleanAddress = address.trim().take(400)
        val cleanQr = qrCodeBase64.trim()

        if (cleanName.length !in 2..120) {
            return Result.failure(IllegalArgumentException("Studio name must be 2–120 characters."))
        }
        if (cleanQr.length > 350_000) {
            return Result.failure(IllegalArgumentException("QR image is too large. Please pick a smaller image."))
        }

        val path = "studioProfile/main"
        return try {
            val adminUid = requireUserId()
            db.collection("studioProfile")
                .document("main")
                .set(
                    mapOf(
                        "studioName" to cleanName,
                        "phoneNumbers" to cleanPhones,
                        "email" to cleanEmail,
                        "address" to cleanAddress,
                        "qrCodeBase64" to cleanQr,
                        "updatedBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- DELETE TEAM MEMBER & BULK WIPE ---

    suspend fun deleteTeamMember(member: StudioUser): Result<Unit> {
        var currentPath = "users/${member.uid}"
        return try {
            val adminUid = requireUserId()
            if (member.uid == adminUid) {
                return Result.failure(IllegalArgumentException("Use Reset App Data to remove your own Admin profile."))
            }

            suspend fun deleteWhere(collection: String, field: String, value: String) {
                currentPath = collection
                val snap = db.collection(collection).whereEqualTo(field, value).get().await()
                snap.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }

            deleteWhere("assignments", "staffUid", member.uid)
            deleteWhere("messages", "staffUid", member.uid)
            deleteWhere("payments", "staffUid", member.uid)
            deleteWhere("notifications", "recipientUid", member.uid)

            if (member.username.isNotBlank()) {
                currentPath = "usernames/${member.username}"
                runCatching { db.collection("usernames").document(member.username).delete().await() }
            }

            currentPath = "admins/${member.uid}"
            runCatching { db.collection("admins").document(member.uid).delete().await() }

            currentPath = "users/${member.uid}"
            db.collection("users").document(member.uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun wipeAllClientsAndBookings(): Result<Int> {
        var currentPath = "clients"
        return try {
            requireUserId()
            suspend fun deleteCollection(name: String): Int {
                currentPath = name
                val docs = db.collection(name).get().await().documents
                docs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
                return docs.size
            }
            deleteCollection("assignments")
            deleteCollection("events")
            deleteCollection("bookings")
            val deletedClients = deleteCollection("clients")
            Result.success(deletedClients)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun wipeAllTeamMembers(): Result<Int> {
        var currentPath = "users"
        return try {
            val adminUid = requireUserId()
            suspend fun deleteCollectionExceptSelf(name: String, keepUid: String? = null): Int {
                currentPath = name
                val docs = db.collection(name).get().await().documents
                    .filter { keepUid == null || it.id != keepUid }
                docs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
                return docs.size
            }

            deleteCollectionExceptSelf("assignments")
            deleteCollectionExceptSelf("messages")
            deleteCollectionExceptSelf("payments")
            deleteCollectionExceptSelf("notifications")
            runCatching {
                val usernames = db.collection("usernames").get().await().documents
                    .filter { it.getString("uid") != adminUid }
                usernames.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            runCatching { deleteCollectionExceptSelf("admins", keepUid = adminUid) }
            val deletedMembers = deleteCollectionExceptSelf("users", keepUid = adminUid)
            Result.success(deletedMembers)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, currentPath)
            Result.failure(e)
        }
    }

    // --- FULL STUDIO RESET (FRESH START) ---

    suspend fun wipeAllStudioData(context: Context): Result<Unit> {
        var currentPath = "studio_reset"
        return try {
            val adminUid = requireUserId()

            suspend fun deleteCollection(name: String, deferUid: String? = null) {
                currentPath = name
                val snapshot = db.collection(name).get().await()
                val docs = snapshot.documents
                val primaryDocs = if (deferUid != null) docs.filter { it.id != deferUid } else docs
                val deferredDoc = if (deferUid != null) docs.firstOrNull { it.id == deferUid } else null

                primaryDocs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
                if (deferredDoc != null) {
                    deferredDoc.reference.delete().await()
                }
            }

            // Delete operational collections first
            deleteCollection("assignments")
            deleteCollection("events")
            deleteCollection("bookings")
            deleteCollection("clients")
            deleteCollection("messages")
            deleteCollection("payments")
            deleteCollection("notifications")
            runCatching { deleteCollection("usernames") }

            // Delete shared studio details profile
            currentPath = "studioProfile/main"
            runCatching { db.collection("studioProfile").document("main").delete().await() }

            // Delete all staff & admin user profiles (self last)
            deleteCollection("users", deferUid = adminUid)

            // Delete all admin records (self very last)
            runCatching { deleteCollection("admins", deferUid = adminUid) }

            // Clear local notification tracking & phone notification bar
            val appContext = context.applicationContext
            StudioNotificationHelper.cancelAllSystemNotifications(appContext)
            appContext.getSharedPreferences("moments_clicker_system_notifs", Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, currentPath)
            Result.failure(e)
        }
    }

    // --- HELPERS ---

    private fun validateEventDraft(draft: EventDraft): String? {
        if (draft.eventName.trim().length !in 2..100) return "Event name must be 2–100 characters."
        if (!isValidIsoDate(draft.eventDate.trim())) return "Event date must use YYYY-MM-DD format."
        if (draft.startTime.trim().length !in 1..20) return "Start time is required."
        if (draft.endTime.trim().length !in 1..20) return "End time is required."
        if (draft.venueName.trim().length !in 2..200) return "Venue name must be 2–200 characters."
        if (draft.mapsUrl.trim().length > 500) return "Maps URL is too long."
        if (draft.notes.trim().length > 1000) return "Event notes cannot exceed 1000 characters."
        return null
    }

    private fun logFlowErrorIfAuthenticated(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        } else {
            Log.d(REPO_TAG, "Ignored listener teardown error on $path after sign-out")
        }
    }
}
