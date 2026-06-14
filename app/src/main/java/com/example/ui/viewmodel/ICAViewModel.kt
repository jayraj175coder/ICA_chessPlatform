package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.*
import com.example.data.repository.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface UiEvent {
    data class ShowToast(val message: String, val isError: Boolean = false) : UiEvent
    data class ShowSnackbar(val message: String, val isError: Boolean = false) : UiEvent
}

class ICAViewModel(
    val authRepository: AuthRepository,
    val scheduleRepository: ScheduleRepository,
    val studentRepository: StudentRepository,
    val assignmentRepository: AssignmentRepository,
    val chatRepository: ChatRepository,
    val pollRepository: PollRepository,
    val attendanceRepository: AttendanceRepository,
    val paymentRepository: PaymentRepository,
    val trialBookingRepository: TrialBookingRepository,
    val tournamentTracker: TournamentTracker
) : ViewModel() {

    private val _uiEvent = MutableSharedFlow<UiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    // Auth & Session States
    val currentUserEmail = authRepository.currentUserEmail
    val isParentView = authRepository.isParentView
    val lastInteractionTime = authRepository.lastInteractionTime
    
    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val _isLoginLoading = MutableStateFlow(false)
    val isLoginLoading: StateFlow<String?> = _isLoginLoading.map { if (it) "Loading" else null }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    // Student Management States
    val students = studentRepository.students.map { list ->
        list.filter { !it.isDeleted }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    private val _selectedStudentId = MutableStateFlow<String?>(null)
    val selectedStudentId: StateFlow<String?> = _selectedStudentId.asStateFlow()

    val selectedStudent = combine(students, _selectedStudentId) { list, id ->
        list.find { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    // Schedule System State
    val schedules = scheduleRepository.schedules

    // Assignments State
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val assignments = _selectedStudentId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList())
        else assignmentRepository.getAssignmentsForStudent(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    // Group Chat States
    val chatMessages = chatRepository.messages
    val isCoachTyping = chatRepository.isCoachTyping
    val chatBadgeCount = chatRepository.unreadBadgeCount

    // Polls State
    val polls = pollRepository.polls

    // Payments State
    val paymentHistory = paymentRepository.paymentHistory
    val availablePlans = paymentRepository.availablePlans

    private val _paymentLoading = MutableStateFlow(false)
    val paymentLoading: StateFlow<Boolean> = _paymentLoading.asStateFlow()

    private val _paymentSuccess = MutableStateFlow<String?>(null)
    val paymentSuccess: StateFlow<String?> = _paymentSuccess.asStateFlow()

    // Interactive Payment Portal Dialog States
    private val _isShowingPaymentGateway = MutableStateFlow(false)
    val isShowingPaymentGateway: StateFlow<Boolean> = _isShowingPaymentGateway.asStateFlow()

    private val _gatewayPlanType = MutableStateFlow("Monthly")
    val gatewayPlanType: StateFlow<String> = _gatewayPlanType.asStateFlow()

    private val _gatewayAmount = MutableStateFlow(25000.0)
    val gatewayAmount: StateFlow<Double> = _gatewayAmount.asStateFlow()

    // Face biometric scan & Facebook check-in States
    private val _isFaceScanning = MutableStateFlow(false)
    val isFaceScanning: StateFlow<Boolean> = _isFaceScanning.asStateFlow()

    private val _faceScanSuccess = MutableStateFlow<String?>(null)
    val faceScanSuccess: StateFlow<String?> = _faceScanSuccess.asStateFlow()

    // Trial Booking State
    val trialBookings = trialBookingRepository.bookings
    private val _trialSuccess = MutableStateFlow(false)
    val trialSuccess: StateFlow<Boolean> = _trialSuccess.asStateFlow()

    // Tournament State
    val upcomingTournaments = tournamentTracker.upcomingTournaments

    // Scheduled Alerts states
    private val _scheduledAlerts = MutableStateFlow<Set<String>>(emptySet())
    val scheduledAlerts: StateFlow<Set<String>> = _scheduledAlerts.asStateFlow()

    private val _activeOnScreenNotification = MutableStateFlow<ScheduleAlertNotification?>(null)
    val activeOnScreenNotification: StateFlow<ScheduleAlertNotification?> = _activeOnScreenNotification.asStateFlow()

    // AI Insights states
    private val _aiInsights = MutableStateFlow<String?>(null)
    val aiInsights: StateFlow<String?> = _aiInsights.asStateFlow()

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

    init {
        // Set default selected student when list loads
        viewModelScope.launch {
            students.collect { list ->
                if (_selectedStudentId.value == null && list.isNotEmpty()) {
                    _selectedStudentId.value = list.first().id
                }
            }
        }
    }

    // Auth & Context UI
    fun login(email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _loginError.value = null
            _isLoginLoading.value = true
            val success = authRepository.login(email, password)
            _isLoginLoading.value = false
            if (success) {
                _uiEvent.emit(UiEvent.ShowToast("Welcome back to ICA Academy!"))
                onSuccess()
            } else {
                _loginError.value = "Invalid email or matching password (min 6 chars)"
                _uiEvent.emit(UiEvent.ShowToast("Login failed: Invalid credentials or offline state.", isError = true))
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _selectedStudentId.value = null
            _aiInsights.value = null
            _uiEvent.emit(UiEvent.ShowToast("Logged out successfully."))
        }
    }

    fun toggleViewMode() {
        authRepository.toggleContextView()
        viewModelScope.launch {
            _uiEvent.emit(UiEvent.ShowToast("Switched dashboard view context."))
        }
    }

    fun registerTouch() {
        authRepository.registerInteraction()
    }

    // Student CRUD
    fun selectStudent(studentId: String) {
        registerTouch()
        _selectedStudentId.value = studentId
        _aiInsights.value = null // reset AI recommendation for new student context
    }

    fun addStudent(name: String, rating: Int, level: String, platformId: String) {
        registerTouch()
        if (name.isBlank() || platformId.isBlank()) {
            viewModelScope.launch {
                _uiEvent.emit(UiEvent.ShowToast("Student profile error: Fields cannot be blank.", isError = true))
            }
            return
        }
        viewModelScope.launch {
            val newStudent = Student(
                name = name,
                chessRating = rating,
                chessLevel = level,
                platformId = platformId
            )
            studentRepository.addStudent(newStudent)
            _selectedStudentId.value = newStudent.id
            _uiEvent.emit(UiEvent.ShowToast("Student profile '$name' created successfully!", isError = false))
        }
    }

    fun editStudent(id: String, name: String, rating: Int, level: String, platformId: String) {
        registerTouch()
        if (name.isBlank() || platformId.isBlank()) {
            viewModelScope.launch {
                _uiEvent.emit(UiEvent.ShowToast("Student profile error: Fields cannot be blank.", isError = true))
            }
            return
        }
        viewModelScope.launch {
            val student = Student(
                id = id,
                name = name,
                chessRating = rating,
                chessLevel = level,
                platformId = platformId
            )
            studentRepository.editStudent(student)
            _uiEvent.emit(UiEvent.ShowToast("Student profile '$name' modified successfully!", isError = false))
        }
    }

    fun softDeleteStudent(id: String) {
        registerTouch()
        viewModelScope.launch {
            studentRepository.softDeleteStudent(id)
            if (_selectedStudentId.value == id) {
                _selectedStudentId.value = students.value.firstOrNull()?.id
            }
            _uiEvent.emit(UiEvent.ShowToast("Student profile unlinked from account."))
        }
    }

    // Assignments
    fun submitAssignment(id: String, driveLink: String, onCompletion: (Boolean, String) -> Unit) {
        registerTouch()
        val studentId = _selectedStudentId.value ?: return
        viewModelScope.launch {
            val success = assignmentRepository.submitAssignmentForStudent(studentId, id, driveLink)
            if (success) {
                onCompletion(true, "Homework submitted securely!")
            } else {
                onCompletion(false, "Invalid URL! Must start with http:// or https://")
            }
        }
    }

    // Chat
    fun sendMessage(text: String, isParentMode: Boolean) {
        registerTouch()
        if (text.isBlank()) return
        viewModelScope.launch {
            chatRepository.sendMessage(text, if (isParentMode) "PARENT" else "STUDENT")
        }
    }

    fun clearChatBadge() {
        chatRepository.markAllAsRead()
    }

    // Polls
    fun voteInPoll(pollId: String, optionIndex: Int) {
        registerTouch()
        viewModelScope.launch {
            pollRepository.voteInPoll(pollId, optionIndex)
        }
    }

    fun createPoll(question: String, options: List<String>) {
        registerTouch()
        if (question.isBlank() || options.size < 2) return
        viewModelScope.launch {
            pollRepository.createPoll(question, options)
        }
    }

    // Attendance
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun getAttendanceForSelectedStudent(): Flow<List<AttendanceRecord>> {
        return _selectedStudentId.flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else attendanceRepository.getAttendanceForStudent(id)
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun getAttendanceAnalyticsForSelectedStudent(): Flow<Map<String, Float>> {
        return _selectedStudentId.flatMapLatest { id ->
            if (id == null) flowOf(emptyMap())
            else attendanceRepository.getAnalytics(id)
        }
    }

    // Payments Dialog Triggers
    fun openPaymentGateway(planType: String, amount: Double) {
        registerTouch()
        val currentStudent = selectedStudent.value
        if (currentStudent == null) {
            _paymentSuccess.value = "ERROR: Please add or select a student first!"
            return
        }
        _gatewayPlanType.value = planType
        _gatewayAmount.value = amount
        _isShowingPaymentGateway.value = true
    }

    fun closePaymentGateway() {
        _isShowingPaymentGateway.value = false
    }

    // Payments
    fun checkoutPayment(planType: String, amount: Double) {
        registerTouch()
        val currentStudent = selectedStudent.value
        if (currentStudent == null) {
            _paymentSuccess.value = "ERROR: Please add or select a student first!"
            viewModelScope.launch {
                _uiEvent.emit(UiEvent.ShowToast("Please add or select a student first!", isError = true))
            }
            return
        }
        viewModelScope.launch {
            _paymentLoading.value = true
            _paymentSuccess.value = null
            _isShowingPaymentGateway.value = false
            try {
                _uiEvent.emit(UiEvent.ShowSnackbar("Connecting to sandbox payment gateway..."))
                val success = paymentRepository.processPayment(
                    studentId = currentStudent.id,
                    studentName = currentStudent.name,
                    planType = planType,
                    amount = amount
                )
                if (success) {
                    _paymentSuccess.value = "Payment of ₹${amount.toInt()} successful for ${currentStudent.name}!"
                    _uiEvent.emit(UiEvent.ShowToast("Tuition Payment secure check-out successful!"))
                } else {
                    _paymentSuccess.value = "Payment failed. Please try again."
                    _uiEvent.emit(UiEvent.ShowToast("Payment failed", isError = true))
                }
            } catch (e: Exception) {
                _paymentSuccess.value = "ERROR: ${e.localizedMessage ?: "Failed transaction"}"
                _uiEvent.emit(UiEvent.ShowToast(e.localizedMessage ?: "Payment error occurred", isError = true))
            } finally {
                _paymentLoading.value = false
            }
        }
    }

    fun refundPayment(paymentId: String) {
        registerTouch()
        viewModelScope.launch {
            _paymentLoading.value = true
            try {
                _uiEvent.emit(UiEvent.ShowSnackbar("Issuing refund transaction..."))
                val success = paymentRepository.refundPayment(paymentId)
                if (success) {
                    _paymentSuccess.value = "Refund processed successfully."
                    _uiEvent.emit(UiEvent.ShowToast("Invoice refund issued successfully."))
                } else {
                    _uiEvent.emit(UiEvent.ShowToast("Unable to complete refund.", isError = true))
                }
            } catch (e: Exception) {
                _uiEvent.emit(UiEvent.ShowToast("Refund failed: ${e.localizedMessage}", isError = true))
            } finally {
                _paymentLoading.value = false
            }
        }
    }

    fun clearPaymentAlert() {
        _paymentSuccess.value = null
    }

    // Biometric Face Scanner Methods & Facebook sharing link
    fun triggerFaceScanAndMarkAttendance(onCompletion: () -> Unit = {}) {
        registerTouch()
        val currentStudent = selectedStudent.value
        if (currentStudent == null) {
            viewModelScope.launch {
                _uiEvent.emit(UiEvent.ShowToast("Please select a student context first.", isError = true))
            }
            return
        }
        viewModelScope.launch {
            _isFaceScanning.value = true
            _faceScanSuccess.value = null
            _uiEvent.emit(UiEvent.ShowSnackbar("Mapping face coordinates & orbital vectors..."))
            kotlinx.coroutines.delay(2800) // Simulation layer (face mapping, orbital scan, check-in log API)
            _isFaceScanning.value = false
            try {
                val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                val dateStr = sdf.format(java.util.Date())
                attendanceRepository.markAttendance(currentStudent.id, dateStr, "PRESENT")
                _faceScanSuccess.value = "AI Facial Match Verified 100%! Attendance marked as PRESENT for ${currentStudent.name}."
                _uiEvent.emit(UiEvent.ShowToast("Attendance marked PRESENT via AI Biometric Scan!"))
                onCompletion()
            } catch (e: Exception) {
                _uiEvent.emit(UiEvent.ShowToast("Face marking failed: ${e.localizedMessage}", isError = true))
            }
        }
    }

    fun markSocialCheckInFacebook() {
        registerTouch()
        val currentStudent = selectedStudent.value ?: return
        viewModelScope.launch {
            _faceScanSuccess.value = "Successfully posted safe class check-in for ${currentStudent.name} to Indian Chess Academy Facebook Community Portal!"
            _uiEvent.emit(UiEvent.ShowToast("Facebook community check-in posted!"))
        }
    }

    fun clearFaceScanAlert() {
        _faceScanSuccess.value = null
    }

    // QR Attendance Scanner Methods
    private val _isQRScanning = MutableStateFlow(false)
    val isQRScanning: StateFlow<Boolean> = _isQRScanning.asStateFlow()

    private val _qrScanSuccess = MutableStateFlow<String?>(null)
    val qrScanSuccess: StateFlow<String?> = _qrScanSuccess.asStateFlow()

    fun triggerQRScanAndMarkAttendance(className: String, onCompletion: () -> Unit = {}) {
        registerTouch()
        val currentStudent = selectedStudent.value
        if (currentStudent == null) {
            viewModelScope.launch {
                _uiEvent.emit(UiEvent.ShowToast("Select student profile to check-in.", isError = true))
            }
            return
        }
        viewModelScope.launch {
            _isQRScanning.value = true
            _qrScanSuccess.value = null
            _uiEvent.emit(UiEvent.ShowSnackbar("Analyzing scanned QR code frames..."))
            kotlinx.coroutines.delay(2200) // Simulation layer (QR frame parsing, security key extraction)
            _isQRScanning.value = false
            try {
                val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                val dateStr = sdf.format(java.util.Date())
                attendanceRepository.markAttendance(currentStudent.id, dateStr, "PRESENT")
                _qrScanSuccess.value = "Class QR Verified! Mark attendance PRESENT for ${currentStudent.name} in '$className' course successfully."
                _uiEvent.emit(UiEvent.ShowToast("Attendance marked PRESENT via Class QR Scan!"))
                onCompletion()
            } catch (e: Exception) {
                _uiEvent.emit(UiEvent.ShowToast("QR scan matching error: ${e.localizedMessage}", isError = true))
            }
        }
    }

    fun clearQRScanAlert() {
        _qrScanSuccess.value = null
    }

    // Trial Bookings
    fun bookTrialClass(parentName: String, studentName: String, contact: String, preferredDate: String, notes: String) {
        registerTouch()
        if (parentName.isBlank() || studentName.isBlank() || contact.isBlank()) {
            viewModelScope.launch {
                _uiEvent.emit(UiEvent.ShowToast("Please enter Parent Name, Student Name, and Contact Number.", isError = true))
            }
            return
        }
        viewModelScope.launch {
            _trialSuccess.value = false
            try {
                val booking = TrialBooking(
                    parentName = parentName,
                    studentName = studentName,
                    contactNumber = contact,
                    preferredDate = preferredDate,
                    notes = notes
                )
                val success = trialBookingRepository.bookTrial(booking)
                _trialSuccess.value = success
                if (success) {
                    _uiEvent.emit(UiEvent.ShowToast("Academy chess trial booked for $studentName!"))
                } else {
                    _uiEvent.emit(UiEvent.ShowToast("Error booking trial slot. Try again.", isError = true))
                }
            } catch (e: Exception) {
                _uiEvent.emit(UiEvent.ShowToast("Booking error: ${e.localizedMessage}", isError = true))
            }
        }
    }

    fun clearTrialSuccess() {
        _trialSuccess.value = false
    }

    // AI Progress Insights (Gemini Call)
    fun fetchAiInsights() {
        registerTouch()
        val student = selectedStudent.value ?: return
        val analytics = ChessGrowthData.getStudentAnalytics(student.id)
        viewModelScope.launch {
            _isAiLoading.value = true
            _aiInsights.value = "Consulting Grandmaster Ramesh & Gemini Engine..."
            val recommendation = AIService.generateInsights(student, analytics)
            _aiInsights.value = recommendation
            _isAiLoading.value = false
        }
    }

    // Scheduling Alert system methods
    fun toggleScheduleAlert(schedule: Schedule) {
        registerTouch()
        val currentAlerts = _scheduledAlerts.value.toMutableSet()
        if (currentAlerts.contains(schedule.id)) {
            currentAlerts.remove(schedule.id)
            _scheduledAlerts.value = currentAlerts
        } else {
            currentAlerts.add(schedule.id)
            _scheduledAlerts.value = currentAlerts
            
            // Initiate simulated countdown to trigger notification (e.g. 1500 MS simulation delay)
            viewModelScope.launch {
                kotlinx.coroutines.delay(1500)
                // Trigger the alert 30 minutes before startTime
                val alertTime = calculateAlertTime(schedule.startTime)
                _activeOnScreenNotification.value = ScheduleAlertNotification(
                    scheduleId = schedule.id,
                    batchName = schedule.batchName,
                    coachName = schedule.coachName,
                    startTime = schedule.startTime,
                    alertTime = alertTime
                )
            }
        }
    }

    fun dismissOnScreenNotification() {
        _activeOnScreenNotification.value = null
    }

    fun triggerManualSimulationNotification(schedule: Schedule) {
        registerTouch()
        val alertTime = calculateAlertTime(schedule.startTime)
        _activeOnScreenNotification.value = ScheduleAlertNotification(
            scheduleId = schedule.id,
            batchName = schedule.batchName,
            coachName = schedule.coachName,
            startTime = schedule.startTime,
            alertTime = alertTime
        )
    }

    fun calculateAlertTime(startTime: String): String {
        return try {
            val parts = startTime.split(":")
            if (parts.size == 2) {
                val hours = parts[0].toInt()
                val minutes = parts[1].toInt()
                var totalMinutes = hours * 60 + minutes - 30
                if (totalMinutes < 0) {
                    totalMinutes += 24 * 60
                }
                val alertHours = totalMinutes / 60
                val alertMinutes = totalMinutes % 60
                String.format("%02d:%02d", alertHours, alertMinutes)
            } else {
                "Unknown"
            }
        } catch (e: Exception) {
            "Unknown"
        }
    }

    // Standard ViewModel Factory
    companion object {
        fun provideFactory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ICAViewModel(
                        authRepository = container.authRepository,
                        scheduleRepository = container.scheduleRepository,
                        studentRepository = container.studentRepository,
                        assignmentRepository = container.assignmentRepository,
                        chatRepository = container.chatRepository,
                        pollRepository = container.pollRepository,
                        attendanceRepository = container.attendanceRepository,
                        paymentRepository = container.paymentRepository,
                        trialBookingRepository = container.trialBookingRepository,
                        tournamentTracker = container.tournamentTracker
                    ) as T
                }
            }
    }
}
