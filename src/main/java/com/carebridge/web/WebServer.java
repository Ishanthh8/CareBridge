package com.carebridge.web;

import com.carebridge.model.Alert;
import com.carebridge.model.AlertSeverity;
import com.carebridge.model.AppointmentTask;
import com.carebridge.model.CarePlan;
import com.carebridge.model.Doctor;
import com.carebridge.model.ExerciseTask;
import com.carebridge.model.Caregiver;
import com.carebridge.model.FamilyMember;
import com.carebridge.model.FamilyPermission;
import com.carebridge.model.HealthObservation;
import com.carebridge.model.MedicationTask;
import com.carebridge.model.Patient;
import com.carebridge.model.Task;
import com.carebridge.model.TaskPriority;
import com.carebridge.model.VitalCheckTask;
import com.carebridge.model.TaskStatus;
import com.carebridge.model.TimelineEvent;
import com.carebridge.model.AuditLog;

import com.carebridge.repository.PatientRepository;
import com.carebridge.repository.CarePlanRepository;
import com.carebridge.repository.CaregiverRepository;
import com.carebridge.repository.FamilyMemberRepository;
import com.carebridge.repository.FamilyPermissionRepository;
import com.carebridge.repository.TaskRepository;

import com.carebridge.config.DatabaseConnection;
import com.carebridge.service.AlertService;
import com.carebridge.service.AuditLogService;
import com.carebridge.service.FamilyAccessService;
import com.carebridge.service.HealthObservationService;
import com.carebridge.service.PatientService;
import com.carebridge.service.TaskAssignmentService;
import com.carebridge.service.TaskSearchService;
import com.carebridge.service.TimelineService;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class WebServer {

    private static final int PORT = 8080;

    private static final PatientRepository patientRepository =
            new PatientRepository();

    private static final TaskRepository taskRepository =
            new TaskRepository();

    private static final CarePlanRepository carePlanRepository =
            new CarePlanRepository();

    private static final CaregiverRepository caregiverRepository =
            new CaregiverRepository();

    private static final FamilyMemberRepository familyMemberRepository =
            new FamilyMemberRepository();

    private static final FamilyPermissionRepository familyPermissionRepository =
            new FamilyPermissionRepository();

    private static final PatientService patientService =
            new PatientService();

    private static final TaskAssignmentService assignmentService =
            new TaskAssignmentService();

    private static final TaskSearchService taskSearchService =
            new TaskSearchService();

    private static final HealthObservationService observationService =
            new HealthObservationService();

    private static final AlertService alertService =
            new AlertService();

    private static final AuditLogService auditLogService =
            new AuditLogService();

    private static final TimelineService timelineService =
            new TimelineService();

    private static final FamilyAccessService familyAccessService =
            new FamilyAccessService();

    private static final List<Caregiver> caregivers =
            new ArrayList<>();

    private static final List<FamilyMember> familyMembers =
            new ArrayList<>();

    private static final Set<String> sessions =
            new HashSet<>();

    private static final Map<String, String> sessionRoles =
            new HashMap<>();

    private static final Map<String, Integer> sessionPatientIds =
            new HashMap<>();

    public static void main(String[] args)
            throws IOException {

        initializeDemoData();

        HttpServer server =
                HttpServer.create(
                        new InetSocketAddress(PORT),
                        0
                );

        server.createContext("/", WebServer::handleHome);
        server.createContext("/login", WebServer::handleLogin);
        server.createContext("/logout", WebServer::handleLogout);
        server.createContext("/patient", WebServer::handlePatient);
        server.createContext("/tasks", WebServer::handleTasks);
        server.createContext("/caregiver", WebServer::handleCaregiver);
        server.createContext("/assign-task", WebServer::handleAssignTask);
        server.createContext("/assign-patient", WebServer::handleAssignPatient);
        server.createContext("/health", WebServer::handleHealth);
        server.createContext("/health-add", WebServer::handleHealthAdd);
        server.createContext("/health-delete", WebServer::handleHealthDelete);
        server.createContext("/alerts", WebServer::handleAlerts);
        server.createContext("/alert-resolve", WebServer::handleAlertResolve);
        server.createContext("/family", WebServer::handleFamily);
        server.createContext("/family-permission", WebServer::handleFamilyPermission);
        server.createContext("/timeline", WebServer::handleTimeline);
        server.createContext("/audit", WebServer::handleAudit);
        server.createContext("/manage", WebServer::handleManage);

        server.setExecutor(null);
        server.start();

        System.out.println("======================================");
        System.out.println("       CAREBRIDGE WEB SERVER");
        System.out.println("======================================");
        System.out.println("Website running at:");
        System.out.println("http://localhost:" + PORT);
        System.out.println("======================================");
    }

    private static void initializeDemoData() {

        if (caregivers.isEmpty()) {
            try {
                caregivers.addAll(caregiverRepository.findAll());
            } catch (Exception ignored) {
            }
        }

        if (caregivers.isEmpty()) {
            Caregiver c1 = new Caregiver(101, "Caregiver One", "caregiver1@example.com", "9000000001");
            Caregiver c2 = new Caregiver(102, "Caregiver Two", "caregiver2@example.com", "9000000002");
            Caregiver c3 = new Caregiver(103, "Caregiver Three", "caregiver3@example.com", "9000000003");
            caregivers.add(c1);
            caregivers.add(c2);
            caregivers.add(c3);
        }

        if (familyMembers.isEmpty()) {
            try {
                familyMembers.addAll(familyMemberRepository.findAll());
            } catch (Exception ignored) {
            }
        }

        if (familyMembers.isEmpty()) {
            FamilyMember member = new FamilyMember(201, "Family Member One", "familymember@example.com", "Son", "9000000010");
            familyMembers.add(member);
        }

        for (FamilyMember member : familyMembers) {
            try {
                familyAccessService.registerFamilyMember(member);
                for (FamilyPermission permission : familyPermissionRepository.findPermissions(member.getId())) {
                    familyAccessService.grantPermission(member, permission);
                }
            } catch (Exception ignored) {
            }
        }
    }

    private static void handleLogin(
            HttpExchange exchange
    ) throws IOException {

        if ("GET".equalsIgnoreCase(
                exchange.getRequestMethod()
        )) {

            String html =
                    "<div class='hero'>" +
                            "<span class='badge'>SECURE ACCESS</span>" +
                            "<h1>CareBridge Login</h1>" +
                            "<p>Access your patient care dashboard.</p>" +
                            "</div>" +

                            "<div class='card login-card'>" +
                            "<h2>Sign In</h2>" +

                            "<form method='post' action='/login' class='login-form'>" +

                            "<label>Role</label>" +

                            "<select name='role' required>" +
                            "<option value=''>Select Role</option>" +
                            "<option value='PATIENT'>Patient</option>" +
                            "<option value='CAREGIVER'>Caregiver</option>" +
                            "<option value='FAMILY'>Family Member</option>" +
                            "</select>" +

                            "<label>Patient ID</label>" +

                            "<input type='number' name='patientId' value='1' min='1' required>" +

                            "<label>PIN</label>" +

                            "<input type='password' name='pin' value='1234' required>" +

                            "<button class='button' type='submit'>Login</button>" +

                            "</form>" +

                            "<div class='demo-note'>" +
                            "<strong>Demo Login</strong><br>" +
                            "Use PIN 1234 with a valid patient ID." +
                            "</div>" +

                            "</div>";

            sendHtml(
                    exchange,
                    page(
                            "Login",
                            html,
                            null
                    )
            );

            return;
        }

        Map<String, String> form =
                parseForm(exchange);

        String role =
                form.getOrDefault(
                        "role",
                        ""
                ).toUpperCase();

        int patientId =
                parseInt(
                        form.get("patientId"),
                        -1
                );

        String pin =
                form.getOrDefault(
                        "pin",
                        ""
                );

        if (
                patientId <= 0 ||
                        !"1234".equals(pin) ||
                        !(
                                role.equals("PATIENT") ||
                                        role.equals("CAREGIVER") ||
                                        role.equals("FAMILY")
                        )
        ) {

            sendHtml(
                    exchange,
                    page(
                            "Login Failed",

                            "<div class='card'>" +
                                    "<h2>Login Failed</h2>" +
                                    "<p>Invalid role, patient ID or PIN.</p>" +
                                    "<a class='button' href='/login'>Try Again</a>" +
                                    "</div>",

                            null
                    )
            );

            return;
        }

        Patient patient =
                patientRepository.findById(
                        patientId
                );

        if (patient == null) {

            sendHtml(
                    exchange,
                    page(
                            "Patient Not Found",

                            "<div class='card'>" +
                                    "<h2>Patient Not Found</h2>" +
                                    "<p>No patient exists with ID " +
                                    patientId +
                                    ".</p>" +
                                    "<a class='button' href='/login'>Try Again</a>" +
                                    "</div>",

                            null
                    )
            );

            return;
        }

        String sessionId =
                UUID.randomUUID().toString();

        sessions.add(sessionId);

        sessionRoles.put(
                sessionId,
                role
        );

        sessionPatientIds.put(
                sessionId,
                patientId
        );

        exchange.getResponseHeaders()
                .add(
                        "Set-Cookie",
                        "CAREBRIDGE_SESSION=" +
                                sessionId +
                                "; Path=/; HttpOnly"
                );

        redirect(
                exchange,
                "/"
        );
    }

    private static void handleLogout(
            HttpExchange exchange
    ) throws IOException {

        String sessionId =
                getSessionId(exchange);

        if (sessionId != null) {

            sessions.remove(sessionId);
            sessionRoles.remove(sessionId);
            sessionPatientIds.remove(sessionId);
        }

        exchange.getResponseHeaders()
                .add(
                        "Set-Cookie",
                        "CAREBRIDGE_SESSION=; Path=/; Max-Age=0; HttpOnly"
                );

        redirect(
                exchange,
                "/login"
        );
    }

    private static String getSessionId(
            HttpExchange exchange
    ) {

        String cookie =
                exchange.getRequestHeaders()
                        .getFirst("Cookie");

        if (cookie == null) {
            return null;
        }

        for (String part : cookie.split(";")) {

            String value =
                    part.trim();

            if (
                    value.startsWith(
                            "CAREBRIDGE_SESSION="
                    )
            ) {

                return value.substring(
                        "CAREBRIDGE_SESSION=".length()
                );
            }
        }

        return null;
    }

    private static String getCurrentRole(
            HttpExchange exchange
    ) {

        String sessionId =
                getSessionId(exchange);

        if (
                sessionId == null ||
                        !sessions.contains(sessionId)
        ) {

            return null;
        }

        return sessionRoles.get(sessionId);
    }

    private static int getCurrentPatientId(
            HttpExchange exchange
    ) {

        String sessionId =
                getSessionId(exchange);

        if (
                sessionId == null ||
                        !sessions.contains(sessionId)
        ) {

            return -1;
        }

        return sessionPatientIds.getOrDefault(
                sessionId,
                -1
        );
    }

    private static boolean requireRole(
            HttpExchange exchange,
            String... allowedRoles
    ) throws IOException {

        String role =
                getCurrentRole(exchange);

        if (role == null) {

            redirect(
                    exchange,
                    "/login"
            );

            return false;
        }

        for (String allowed : allowedRoles) {

            if (
                    allowed.equalsIgnoreCase(
                            role
                    )
            ) {

                return true;
            }
        }

        sendHtml(
                exchange,
                page(
                        "Access Denied",

                        "<div class='card'>" +
                                "<h2>Access Denied</h2>" +
                                "<p>Your current role does not have permission to access this section.</p>" +
                                "<a class='button' href='/'>Back to Dashboard</a>" +
                                "</div>",

                        role
                )
        );

        return false;
    }

    private static void handleHome(
            HttpExchange exchange
    ) throws IOException {

        String role =
                getCurrentRole(exchange);

        if (role == null) {

            sendHtml(
                    exchange,
                    page(
                            "CareBridge",

                            "<div class='hero'>" +
                                    "<span class='badge'>CAREBRIDGE</span>" +
                                    "<h1>Welcome to CareBridge</h1>" +
                                    "<p>Patient care management in one place.</p>" +
                                    "</div>" +

                                    "<div class='card'>" +
                                    "<h2>Secure Access</h2>" +
                                    "<p>Login to access patient care, tasks, health records, alerts and timelines.</p>" +
                                    "<a class='button' href='/login'>Login</a>" +
                                    "</div>",

                            null
                    )
            );

            return;
        }

        int patientId =
                getCurrentPatientId(exchange);

        Patient patient =
                patientRepository.findById(
                        patientId
                );

        if (patient == null) {

            redirect(
                    exchange,
                    "/logout"
            );

            return;
        }

        List<Task> tasks =
                getPatientTasks(patient);

        int completed = 0;
        int pending = 0;
        int missed = 0;

        for (Task task : tasks) {

            if (task.getStatus() ==
                    TaskStatus.COMPLETED) {

                completed++;

            } else if (
                    task.getStatus() ==
                            TaskStatus.PENDING
            ) {

                pending++;

            } else if (
                    task.getStatus() ==
                            TaskStatus.MISSED
            ) {

                missed++;
            }
        }

        int unresolvedAlerts =
                safeUnresolvedAlerts(
                        patientId
                ).size();

        String caregiver =
                getCaregiverName(patient);

        String html =

                "<div class='hero'>" +
                        "<span class='badge'>" +
                        safe(role) +
                        "</span>" +
                        "<h1>Welcome, " +
                        safe(patient.getName()) +
                        "</h1>" +
                        "<p>Patient ID: " +
                        patientId +
                        " · Caregiver: " +
                        caregiver +
                        "</p>" +
                        "</div>" +

                        "<div class='grid'>" +

                        statCard(
                                "Total Tasks",
                                String.valueOf(tasks.size()),
                                "Care plan tasks"
                        ) +

                        statCard(
                                "Completed",
                                String.valueOf(completed),
                                "Completed tasks"
                        ) +

                        statCard(
                                "Pending",
                                String.valueOf(pending),
                                "Tasks remaining"
                        ) +

                        statCard(
                                "Missed",
                                String.valueOf(missed),
                                "Require attention"
                        ) +

                        statCard(
                                "Alerts",
                                String.valueOf(unresolvedAlerts),
                                "Unresolved alerts"
                        ) +

                        "</div>" +

                        "<div class='card'>" +

                        "<div class='section-header'>" +
                        "<h2>Quick Access</h2>" +
                        "</div>" +

                        "<div class='actions'>" +

                        "<a class='button' href='/patient'>Patient Profile</a>" +
                        "<a class='button' href='/tasks'>Tasks</a>" +
                        "<a class='button' href='/health'>Health</a>" +
                        "<a class='button' href='/alerts'>Alerts</a>" +
                        "<a class='button' href='/timeline'>Timeline</a>";

        if (role.equals("CAREGIVER")) {

            html +=
                    "<a class='button' href='/caregiver'>Caregiver</a>" +
                            "<a class='button' href='/audit'>Audit</a>";
        }

        if (role.equals("FAMILY")) {

            html +=
                    "<a class='button' href='/family'>Family Access</a>";
        }

        html +=

                "</div>" +
                        "</div>" +

                        "<div class='card'>" +

                        "<div class='section-header'>" +
                        "<h2>Recent Tasks</h2>" +
                        "<a class='button small' href='/tasks'>Manage Tasks</a>" +
                        "</div>" +

                        taskPreview(
                                tasks,
                                patientId
                        ) +

                        "</div>";

        sendHtml(
                exchange,
                page(
                        "Dashboard",
                        html,
                        role
                )
        );
    }

    private static void handlePatient(
            HttpExchange exchange
    ) throws IOException {

        if (!requireRole(
                exchange,
                "PATIENT",
                "CAREGIVER",
                "FAMILY"
        )) return;

        int patientId =
                getCurrentPatientId(exchange);

        if (patientId <= 0) {

            redirect(
                    exchange,
                    "/login"
            );

            return;
        }

        Patient patient =
                patientRepository.findById(
                        patientId
                );

        if (patient == null) {

            redirect(
                    exchange,
                    "/"
            );

            return;
        }

        List<Task> tasks =
                getPatientTasks(patient);

        int completed = 0;
        int pending = 0;
        int missed = 0;

        for (Task task : tasks) {

            if (task.getStatus() ==
                    TaskStatus.COMPLETED) {

                completed++;

            } else if (
                    task.getStatus() ==
                            TaskStatus.PENDING
            ) {

                pending++;

            } else if (
                    task.getStatus() ==
                            TaskStatus.MISSED
            ) {

                missed++;
            }
        }

        String html =

                "<div class='hero'>" +
                        "<span class='badge'>PATIENT PROFILE</span>" +
                        "<h1>" +
                        safe(patient.getName()) +
                        "</h1>" +
                        "<p>Patient ID: " +
                        patient.getId() +
                        "</p>" +
                        "</div>" +

                        "<div class='grid'>" +

                        statCard(
                                "Completed",
                                String.valueOf(completed),
                                "Completed tasks"
                        ) +

                        statCard(
                                "Pending",
                                String.valueOf(pending),
                                "Pending tasks"
                        ) +

                        statCard(
                                "Missed",
                                String.valueOf(missed),
                                "Missed tasks"
                        ) +

                        "</div>" +

                        "<div class='card'>" +

                        "<h2>Patient Information</h2>" +

                        "<p><strong>Name:</strong> " +
                        safe(patient.getName()) +
                        "</p>" +

                        "<p><strong>Email:</strong> " +
                        safe(patient.getEmail()) +
                        "</p>" +

                        "<p><strong>Date of Birth:</strong> " +
                        safe(patient.getDateOfBirth()) +
                        "</p>" +

                        "<p><strong>Emergency Contact:</strong> " +
                        safe(patient.getEmergencyContact()) +
                        "</p>" +

                        "<p><strong>Caregiver:</strong> " +
                        getCaregiverName(patient) +
                        "</p>" +

                        "</div>" +

                        "<div class='card'>" +

                        "<div class='section-header'>" +
                        "<h2>Care Management</h2>" +
                        "</div>" +

                        "<div class='actions'>" +

                        "<a class='button' href='/tasks'>Manage Tasks</a>" +
                        "<a class='button' href='/health'>Health Records</a>" +
                        "<a class='button' href='/alerts'>Alerts</a>" +
                        "<a class='button' href='/timeline'>Timeline</a>" +

                        "</div>" +
                        "</div>";

        sendHtml(
                exchange,
                page(
                        "Patient",
                        html,
                        getCurrentRole(exchange)
                )
        );
    }

    private static void handleTasks(
            HttpExchange exchange
    ) throws IOException {

        if (!requireRole(
                exchange,
                "PATIENT",
                "CAREGIVER",
                "FAMILY"
        )) return;

        if ("POST".equalsIgnoreCase(
                exchange.getRequestMethod()
        )) {

            handleTaskStatusUpdate(exchange);
            return;
        }

        int patientId =
                getCurrentPatientId(exchange);

        Patient patient =
                patientRepository.findById(
                        patientId
                );

        if (patient == null) {

            redirect(
                    exchange,
                    "/"
            );

            return;
        }

        Map<String, String> params =
                parseQuery(
                        exchange.getRequestURI()
                                .getRawQuery()
                );

        String search =
                params.getOrDefault(
                        "search",
                        ""
                ).trim();

        String statusFilter =
                params.getOrDefault(
                        "status",
                        ""
                ).trim();

        String priorityFilter =
                params.getOrDefault(
                        "priority",
                        ""
                ).trim();

        List<Task> tasks =
                getPatientTasks(patient);

        if (
                !search.isEmpty() &&
                        patient.getCarePlan() != null
        ) {

            try {

                tasks =
                        taskSearchService.searchByTitle(
                                patient.getCarePlan(),
                                search
                        );

            } catch (Exception ignored) {
            }
        }

        List<Task> filtered =
                new ArrayList<>();

        for (Task task : tasks) {

            boolean statusMatch =
                    statusFilter.isEmpty() ||
                            (
                                    task.getStatus() != null &&
                                            task.getStatus()
                                                    .name()
                                                    .equalsIgnoreCase(
                                                            statusFilter
                                                    )
                            );

            boolean priorityMatch =
                    priorityFilter.isEmpty() ||
                            (
                                    task.getPriority() != null &&
                                            task.getPriority()
                                                    .name()
                                                    .equalsIgnoreCase(
                                                            priorityFilter
                                                    )
                            );

            if (
                    statusMatch &&
                            priorityMatch
            ) {

                filtered.add(task);
            }
        }

        String html =

                "<div class='hero'>" +
                        "<span class='badge'>TASK MANAGEMENT</span>" +
                        "<h1>Patient Tasks</h1>" +
                        "<p>" +
                        safe(patient.getName()) +
                        " · Patient ID " +
                        patientId +
                        "</p>" +
                        "</div>" +

                        "<div class='card'>" +

                        "<h2>Search & Filter</h2>" +

                        "<form method='get' action='/tasks' class='filter-form'>" +

                        "<input type='text' name='search' " +
                        "placeholder='Search task title...' " +
                        "value='" +
                        safe(search) +
                        "'>" +

                        "<select name='status'>" +
                        "<option value=''>All Status</option>" +
                        option("PENDING", statusFilter) +
                        option("COMPLETED", statusFilter) +
                        option("MISSED", statusFilter) +
                        "</select>" +

                        "<select name='priority'>" +
                        "<option value=''>All Priority</option>" +
                        option("LOW", priorityFilter) +
                        option("MEDIUM", priorityFilter) +
                        option("HIGH", priorityFilter) +
                        "</select>" +

                        "<button class='button' type='submit'>Apply</button>" +

                        "<a class='button secondary' href='/tasks'>Reset</a>" +

                        "</form>" +

                        "</div>" +

                        "<div class='card'>" +

                        "<div class='section-header'>" +
                        "<h2>Tasks (" +
                        filtered.size() +
                        ")</h2>" +
                        "</div>" +

                        taskTable(
                                filtered,
                                patientId,
                                getCurrentRole(exchange)
                        ) +

                        "</div>";

        sendHtml(
                exchange,
                page(
                        "Tasks",
                        html,
                        getCurrentRole(exchange)
                )
        );
    }

    private static void handleTaskStatusUpdate(
            HttpExchange exchange
    ) throws IOException {

        String role =
                getCurrentRole(exchange);

        if (
                role == null ||
                        !(
                                role.equals("PATIENT") ||
                                        role.equals("CAREGIVER")
                        )
        ) {

            redirect(
                    exchange,
                    "/login"
            );

            return;
        }

        Map<String, String> form =
                parseForm(exchange);

        int taskId =
                parseInt(
                        form.get("taskId"),
                        -1
                );

        String statusValue =
                form.get("status");

        int patientId =
                getCurrentPatientId(exchange);

        if (
                taskId > 0 &&
                        statusValue != null
        ) {

            try {

                Task task =
                        findTaskForPatient(
                                patientId,
                                taskId
                        );

                if (task == null) {

                    redirect(
                            exchange,
                            "/tasks"
                    );

                    return;
                }

                TaskStatus status =
                        TaskStatus.valueOf(
                                statusValue.toUpperCase()
                        );

                LocalDateTime completedAt =
                        status == TaskStatus.COMPLETED
                                ? LocalDateTime.now()
                                : null;

                taskRepository.updateStatus(
                        taskId,
                        status,
                        completedAt
                );

            } catch (Exception ignored) {
            }
        }

        redirect(
                exchange,
                "/tasks"
        );
    }

    private static void handleAssignTask(
            HttpExchange exchange
    ) throws IOException {

        if (!requireRole(
                exchange,
                "PATIENT",
                "CAREGIVER"
        )) return;

        Map<String, String> params =
                "POST".equalsIgnoreCase(
                        exchange.getRequestMethod()
                )
                        ? parseForm(exchange)
                        : parseQuery(
                        exchange.getRequestURI()
                                .getRawQuery()
                );

        int taskId =
                parseInt(
                        params.get("taskId"),
                        -1
                );

        int patientId =
                getCurrentPatientId(exchange);

        int caregiverId =
                parseInt(
                        params.get("caregiverId"),
                        -1
                );

        Task task =
                findTaskForPatient(
                        patientId,
                        taskId
                );

        if (task != null) {

            if (caregiverId == -1) {

                assignmentService.unassignTask(task);

            } else {

                Caregiver caregiver =
                        findCaregiver(caregiverId);

                if (caregiver != null) {

                    assignmentService.reassignTask(
                            task,
                            caregiver
                    );
                }
            }
        }

        redirect(
                exchange,
                "/tasks"
        );
    }

    private static void handleAssignPatient(
            HttpExchange exchange
    ) throws IOException {

        if (!requireRole(
                exchange,
                "CAREGIVER"
        )) return;

        Map<String, String> form =
                parseForm(exchange);

        int patientId =
                getCurrentPatientId(exchange);

        int caregiverId =
                parseInt(
                        form.get("caregiverId"),
                        -1
                );

        Patient patient =
                patientRepository.findById(
                        patientId
                );

        if (patient != null) {

            if (caregiverId == -1) {

                patientService.unassignCaregiver(patient);

            } else {

                Caregiver caregiver =
                        findCaregiver(caregiverId);

                if (caregiver != null) {

                    patientService.assignCaregiver(
                            patient,
                            caregiver
                    );
                }
            }
        }

        redirect(
                exchange,
                "/caregiver"
        );
    }

    private static void handleCaregiver(
            HttpExchange exchange
    ) throws IOException {

        if (!requireRole(
                exchange,
                "CAREGIVER"
        )) return;

        int patientId =
                getCurrentPatientId(exchange);

        Patient patient =
                patientRepository.findById(
                        patientId
                );

        if (patient == null) {

            redirect(
                    exchange,
                    "/"
            );

            return;
        }

        String html =

                "<div class='hero'>" +
                        "<span class='badge'>CAREGIVER MANAGEMENT</span>" +
                        "<h1>Caregiver Assignment</h1>" +
                        "<p>" +
                        safe(patient.getName()) +
                        " · Patient ID " +
                        patientId +
                        "</p>" +
                        "</div>" +

                        "<div class='card'>" +

                        "<h2>Patient Caregiver</h2>" +

                        caregiverPanel(patient) +

                        "<div class='assignment-box'>" +

                        "<h3>Assign / Reassign Caregiver</h3>" +

                        "<form method='post' action='/assign-patient'>" +

                        "<select name='caregiverId' required>" +

                        "<option value=''>Select caregiver</option>" +

                        caregiverOptions(
                                getAssignedPatientCaregiverId(patient)
                        ) +

                        "</select>" +

                        "<button class='button' type='submit'>" +
                        "Assign Caregiver" +
                        "</button>" +

                        "</form>" +

                        "<form method='post' action='/assign-patient' style='margin-top:10px'>" +

                        "<input type='hidden' name='caregiverId' value='-1'>" +

                        "<button class='button danger' type='submit'>" +
                        "Unassign Caregiver" +
                        "</button>" +

                        "</form>" +

                        "</div>" +
                        "</div>" +

                        "<div class='card'>" +
                        "<h2>Available Caregivers</h2>" +
                        caregiverCards() +
                        "</div>" +

                        "<div class='card'>" +
                        "<h2>Assigned Tasks</h2>" +
                        caregiverTaskSummary(patient) +
                        "</div>";

        sendHtml(
                exchange,
                page(
                        "Caregiver",
                        html,
                        "CAREGIVER"
                )
        );
    }

    private static void handleHealth(
            HttpExchange exchange
    ) throws IOException {

        if (!requireRole(
                exchange,
                "PATIENT",
                "CAREGIVER",
                "FAMILY"
        )) return;

        int patientId =
                getCurrentPatientId(exchange);

        Patient patient =
                patientRepository.findById(
                        patientId
                );

        if (patient == null) {

            redirect(
                    exchange,
                    "/"
            );

            return;
        }

        List<HealthObservation> observations =
                safeObservations(patientId);

        StringBuilder rows =
                new StringBuilder();

        for (HealthObservation observation : observations) {

            rows.append(

                    "<div class='observation'>" +

                            "<div>" +

                            "<strong>" +
                            safe(observation.getType()) +
                            "</strong>" +

                            "<p class='observation-value'>" +
                            safe(observation.getValue()) +
                            " " +
                            safe(observation.getUnit()) +
                            "</p>" +

                            "<p>" +
                            safe(observation.getNotes()) +
                            "</p>" +

                            "<small>" +
                            "Recorded: " +
                            safe(observation.getRecordedAt()) +
                            " · ID: " +
                            observation.getObservationId() +
                            "</small>" +

                            "</div>"
            );

            String role =
                    getCurrentRole(exchange);

            if (
                    "PATIENT".equals(role) ||
                            "CAREGIVER".equals(role)
            ) {

                rows.append(

                        "<form method='post' action='/health-delete'>" +

                                "<input type='hidden' name='observationId' value='" +
                                observation.getObservationId() +
                                "'>" +

                                "<button class='button danger small' type='submit'>" +
                                "Delete" +
                                "</button>" +

                                "</form>"
                );
            }

            rows.append("</div>");
        }

        if (observations.isEmpty()) {

            rows.append(

                    "<div class='empty'>" +
                            "<strong>No health observations</strong>" +
                            "<p>No health records have been added.</p>" +
                            "</div>"
            );
        }

        String role =
                getCurrentRole(exchange);

        String html =

                "<div class='hero'>" +
                        "<span class='badge'>HEALTH OBSERVATIONS</span>" +
                        "<h1>Health Records</h1>" +
                        "<p>" +
                        safe(patient.getName()) +
                        " · Patient ID " +
                        patientId +
                        "</p>" +
                        "</div>";

        if (
                "PATIENT".equals(role) ||
                        "CAREGIVER".equals(role)
        ) {

            html +=

                    "<div class='card'>" +

                            "<h2>Add Observation</h2>" +

                            "<form method='post' action='/health-add' class='health-form'>" +

                            "<input type='number' name='observationId' placeholder='Observation ID' required>" +

                            "<input type='text' name='type' placeholder='Type' required>" +

                            "<input type='number' step='any' name='value' placeholder='Value' required>" +

                            "<input type='text' name='unit' placeholder='Unit' required>" +

                            "<input type='text' name='notes' placeholder='Notes'>" +

                            "<button class='button' type='submit'>Save Observation</button>" +

                            "</form>" +

                            "</div>";
        }

        html +=

                "<div class='card'>" +

                        "<div class='section-header'>" +
                        "<h2>Observations (" +
                        observations.size() +
                        ")</h2>" +
                        "</div>" +

                        rows +

                        "</div>";

        sendHtml(
                exchange,
                page(
                        "Health",
                        html,
                        role
                )
        );
    }

    private static void handleHealthAdd(
            HttpExchange exchange
    ) throws IOException {

        if (!requireRole(
                exchange,
                "PATIENT",
                "CAREGIVER"
        )) return;

        Map<String, String> form =
                parseForm(exchange);

        int patientId =
                getCurrentPatientId(exchange);

        int observationId =
                parseInt(
                        form.get("observationId"),
                        -1
                );

        String type =
                form.get("type");

        String unit =
                form.get("unit");

        String notes =
                form.getOrDefault(
                        "notes",
                        ""
                );

        double value =
                parseDouble(
                        form.get("value"),
                        Double.NaN
                );

        if (
                patientId > 0 &&
                        observationId > 0 &&
                        type != null &&
                        unit != null &&
                        !Double.isNaN(value)
        ) {

            try {

                HealthObservation observation =
                        new HealthObservation(
                                observationId,
                                patientId,
                                type,
                                value,
                                unit,
                                notes
                        );

                observationService.addObservation(
                        observation
                );

            } catch (Exception ignored) {
            }
        }

        redirect(
                exchange,
                "/health"
        );
    }

    private static void handleHealthDelete(
            HttpExchange exchange
    ) throws IOException {

        if (!requireRole(
                exchange,
                "PATIENT",
                "CAREGIVER"
        )) return;

        Map<String, String> form =
                parseForm(exchange);

        int observationId =
                parseInt(
                        form.get("observationId"),
                        -1
                );

        if (observationId > 0) {

            try {

                observationService.deleteObservation(
                        observationId
                );

            } catch (Exception ignored) {
            }
        }

        redirect(
                exchange,
                "/health"
        );
    }

    private static void handleAlerts(
            HttpExchange exchange
    ) throws IOException {

        if (!requireRole(
                exchange,
                "PATIENT",
                "CAREGIVER",
                "FAMILY"
        )) return;

        int patientId =
                getCurrentPatientId(exchange);

        Patient patient =
                patientRepository.findById(
                        patientId
                );

        if (patient == null) {

            redirect(
                    exchange,
                    "/"
            );

            return;
        }

        List<Alert> alerts =
                safeAlerts(patientId);

        List<Alert> unresolved =
                safeUnresolvedAlerts(patientId);

        StringBuilder list =
                new StringBuilder();

        for (Alert alert : alerts) {

            list.append(

                    "<div class='alert-card " +

                            (
                                    alert.isResolved()
                                            ? "resolved"
                                            : "active"
                            ) +

                            "'>" +

                            "<div>" +

                            "<div class='task-title-row'>" +

                            "<h3>Alert #" +
                            alert.getAlertId() +
                            "</h3>" +

                            "<span class='severity'>" +
                            safe(alert.getSeverity()) +
                            "</span>" +

                            (
                                    alert.isResolved()
                                            ?
                                            "<span class='status status-completed'>RESOLVED</span>"
                                            :
                                            "<span class='status status-missed'>ACTIVE</span>"
                            ) +

                            "</div>" +

                            "<p>" +
                            safe(alert.getMessage()) +
                            "</p>" +

                            "</div>"
            );

            if (
                    !alert.isResolved() &&
                            "CAREGIVER".equals(
                                    getCurrentRole(exchange)
                            )
            ) {

                list.append(

                        "<form method='post' action='/alert-resolve'>" +

                                "<input type='hidden' name='alertId' value='" +
                                alert.getAlertId() +
                                "'>" +

                                "<button class='button small' type='submit'>" +
                                "Resolve" +
                                "</button>" +

                                "</form>"
                );
            }

            list.append("</div>");
        }

        if (alerts.isEmpty()) {

            list.append(

                    "<div class='empty'>" +
                            "<strong>No alerts</strong>" +
                            "<p>This patient has no recorded alerts.</p>" +
                            "</div>"
            );
        }

        String html =

                "<div class='hero'>" +
                        "<span class='badge'>ALERT CENTER</span>" +
                        "<h1>Patient Alerts</h1>" +
                        "<p>" +
                        safe(patient.getName()) +
                        " · " +
                        unresolved.size() +
                        " unresolved" +
                        "</p>" +
                        "</div>" +

                        "<div class='grid'>" +

                        statCard(
                                "Total Alerts",
                                String.valueOf(alerts.size()),
                                "All alerts"
                        ) +

                        statCard(
                                "Unresolved",
                                String.valueOf(unresolved.size()),
                                "Require attention"
                        ) +

                        "</div>" +

                        "<div class='card'>" +

                        "<div class='section-header'>" +
                        "<h2>Alerts</h2>" +
                        "</div>" +

                        list +

                        "</div>";

        sendHtml(
                exchange,
                page(
                        "Alerts",
                        html,
                        getCurrentRole(exchange)
                )
        );
    }

    private static void handleAlertResolve(
            HttpExchange exchange
    ) throws IOException {

        if (!requireRole(
                exchange,
                "CAREGIVER"
        )) return;

        Map<String, String> form =
                parseForm(exchange);

        int alertId =
                parseInt(
                        form.get("alertId"),
                        -1
                );

        if (alertId > 0) {

            try {

                alertService.resolveAlert(
                        alertId
                );

            } catch (Exception ignored) {
            }
        }

        redirect(
                exchange,
                "/alerts"
        );
    }

    private static void handleFamily(
            HttpExchange exchange
    ) throws IOException {

        if (!requireRole(
                exchange,
                "FAMILY"
        )) return;

        int patientId =
                getCurrentPatientId(exchange);

        Patient patient =
                patientRepository.findById(
                        patientId
                );

        if (patient == null) {

            redirect(
                    exchange,
                    "/"
            );

            return;
        }

        StringBuilder cards =
                new StringBuilder();

        for (FamilyMember member : familyMembers) {

            cards.append(

                    "<div class='family-card'>" +

                            "<div class='avatar'>" +
                            initials(member.getName()) +
                            "</div>" +

                            "<div class='family-info'>" +

                            "<h3>" +
                            safe(member.getName()) +
                            "</h3>" +

                            "<p>ID: " +
                            member.getId() +
                            " · " +
                            safe(member.getRelationship()) +
                            "</p>" +

                            "<p>" +
                            safe(member.getEmail()) +
                            " · " +
                            safe(member.getPhoneNumber()) +
                            "</p>" +

                            "<div class='permission-grid'>"
            );

            for (FamilyPermission permission :
                    FamilyPermission.values()) {

                boolean granted = false;

                try {

                    granted =
                            familyAccessService.hasPermission(
                                    member,
                                    permission
                            );

                } catch (Exception ignored) {
                }

                cards.append(

                        "<div class='permission-row'>" +

                                "<span>" +
                                safe(permission.name()) +
                                "</span>" +

                                "<span class='permission-state " +
                                (granted ? "granted" : "revoked") +
                                "'>" +

                                (granted
                                        ? "GRANTED"
                                        : "NOT GRANTED") +

                                "</span>" +

                                "<form method='post' action='/family-permission'>" +

                                "<input type='hidden' name='memberId' value='" +
                                member.getId() +
                                "'>" +

                                "<input type='hidden' name='permission' value='" +
                                permission.name() +
                                "'>" +

                                "<input type='hidden' name='action' value='" +
                                (granted ? "revoke" : "grant") +
                                "'>" +

                                "<button class='button small' type='submit'>" +

                                (granted ? "Revoke" : "Grant") +

                                "</button>" +

                                "</form>" +

                                "</div>"
                );
            }

            cards.append(
                    "</div></div></div>"
            );
        }

        String html =

                "<div class='hero'>" +
                        "<span class='badge'>FAMILY ACCESS</span>" +
                        "<h1>Family Permissions</h1>" +
                        "<p>Manage family access for " +
                        safe(patient.getName()) +
                        ".</p>" +
                        "</div>" +

                        "<div class='card'>" +

                        "<div class='section-header'>" +
                        "<h2>Family Members</h2>" +
                        "</div>" +

                        cards +

                        "</div>";

        sendHtml(
                exchange,
                page(
                        "Family",
                        html,
                        "FAMILY"
                )
        );
    }

    private static void handleFamilyPermission(
            HttpExchange exchange
    ) throws IOException {

        if (!requireRole(
                exchange,
                "FAMILY"
        )) return;

        Map<String, String> form =
                parseForm(exchange);

        int memberId =
                parseInt(
                        form.get("memberId"),
                        -1
                );

        String permissionValue =
                form.get("permission");

        String action =
                form.get("action");

        FamilyMember member =
                findFamilyMember(memberId);

        if (
                member != null &&
                        permissionValue != null
        ) {

            try {

                FamilyPermission permission =
                        FamilyPermission.valueOf(
                                permissionValue
                        );

                if (
                        "grant".equalsIgnoreCase(
                                action
                        )
                ) {

                    familyAccessService.grantPermission(
                            member,
                            permission
                    );

                } else if (
                        "revoke".equalsIgnoreCase(
                                action
                        )
                ) {

                    familyAccessService.revokePermission(
                            member,
                            permission
                    );
                }

            } catch (Exception ignored) {
            }
        }

        redirect(
                exchange,
                "/family"
        );
    }

    private static void handleTimeline(
            HttpExchange exchange
    ) throws IOException {

        if (!requireRole(
                exchange,
                "PATIENT",
                "CAREGIVER",
                "FAMILY"
        )) return;

        int patientId =
                getCurrentPatientId(exchange);

        Patient patient =
                patientRepository.findById(
                        patientId
                );

        if (patient == null) {

            redirect(
                    exchange,
                    "/"
            );

            return;
        }

        List<TimelineEvent> events =
                safeTimeline(patientId);

        StringBuilder list =
                new StringBuilder();

        for (TimelineEvent event : events) {

            list.append(

                    "<div class='timeline-item'>" +

                            "<div class='timeline-dot'></div>" +

                            "<div class='timeline-content'>" +

                            "<span class='badge'>" +
                            safe(event.getEventType()) +
                            "</span>" +

                            "<h3>" +
                            safe(event.getDescription()) +
                            "</h3>" +

                            "<small>" +
                            "Event ID: " +
                            event.getEventId() +
                            " · " +
                            safe(event.getCreatedAt()) +
                            "</small>" +

                            "</div>" +

                            "</div>"
            );
        }

        if (events.isEmpty()) {

            list.append(

                    "<div class='empty'>" +
                            "<strong>No timeline events</strong>" +
                            "<p>No events have been recorded.</p>" +
                            "</div>"
            );
        }

        String html =

                "<div class='hero'>" +
                        "<span class='badge'>PATIENT TIMELINE</span>" +
                        "<h1>Care Timeline</h1>" +
                        "<p>" +
                        safe(patient.getName()) +
                        " · Patient ID " +
                        patientId +
                        "</p>" +
                        "</div>" +

                        "<div class='card'>" +

                        "<div class='section-header'>" +
                        "<h2>Timeline Events (" +
                        events.size() +
                        ")</h2>" +
                        "</div>" +

                        "<div class='timeline'>" +
                        list +
                        "</div>" +

                        "</div>";

        sendHtml(
                exchange,
                page(
                        "Timeline",
                        html,
                        getCurrentRole(exchange)
                )
        );
    }

    private static void handleAudit(
            HttpExchange exchange
    ) throws IOException {

        if (!requireRole(
                exchange,
                "CAREGIVER"
        )) return;

        int patientId =
                getCurrentPatientId(exchange);

        Patient patient =
                patientRepository.findById(
                        patientId
                );

        if (patient == null) {

            redirect(
                    exchange,
                    "/"
            );

            return;
        }

        List<AuditLog> logs =
                new ArrayList<>();

        try {

            logs =
                    auditLogService.getLogsByActor(
                            patientId
                    );

        } catch (Exception ignored) {
        }

        StringBuilder list =
                new StringBuilder();

        for (AuditLog log : logs) {

            list.append(

                    "<div class='audit-row'>" +

                            "<strong>#" +
                            log.getLogId() +
                            "</strong>" +

                            "<span>" +
                            safe(log.getActorRole()) +
                            "</span>" +

                            "<span class='audit-action'>" +
                            safe(log.getAction()) +
                            "</span>" +

                            "<span>" +
                            safe(log.getDetails()) +
                            "</span>" +

                            "<small>" +
                            safe(log.getTimestamp()) +
                            "</small>" +

                            "</div>"
            );
        }

        if (logs.isEmpty()) {

            list.append(

                    "<div class='empty'>" +
                            "<strong>No audit logs</strong>" +
                            "<p>No audit records were found.</p>" +
                            "</div>"
            );
        }

        String html =

                "<div class='hero'>" +
                        "<span class='badge'>AUDIT LOGGING</span>" +
                        "<h1>Audit Trail</h1>" +
                        "<p>Recorded system actions for " +
                        safe(patient.getName()) +
                        ".</p>" +
                        "</div>" +

                        "<div class='card'>" +

                        "<div class='section-header'>" +
                        "<h2>Audit Records (" +
                        logs.size() +
                        ")</h2>" +
                        "</div>" +

                        list +

                        "</div>";

        sendHtml(
                exchange,
                page(
                        "Audit",
                        html,
                        "CAREGIVER"
                )
        );
    }

    private static void handleManage(HttpExchange exchange) throws IOException {
        if (getCurrentRole(exchange) == null) {
            redirect(exchange, "/login");
            return;
        }

        if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            Map<String, String> form = parseForm(exchange);
            String action = form.getOrDefault("action", "");
            try {
                switch (action) {
                    case "addPatient" -> addPatientFromWeb(form);
                    case "addCaregiver" -> addCaregiverFromWeb(form);
                    case "addCarePlan" -> addCarePlanFromWeb(form);
                    case "assignCarePlan" -> assignCarePlanFromWeb(form);
                    case "addTask" -> addTaskFromWeb(form);
                    case "assignTask" -> assignTaskFromWeb(form);
                    case "addObservation" -> addObservationFromWeb(form);
                    case "addAlert" -> addAlertFromWeb(form);
                    case "addFamily" -> addFamilyFromWeb(form);
                    case "linkFamily" -> linkFamilyFromWeb(form);
                    case "permission" -> permissionFromWeb(form);
                    default -> throw new IllegalArgumentException("Unknown management action.");
                }
                redirect(exchange, "/manage?success=1");
            } catch (Exception e) {
                sendHtml(exchange, page("Management Error",
                        "<div class='card error'><h2>Operation failed</h2><p>" +
                                safe(e.getMessage()) +
                                "</p><a class='button' href='/manage'>Back to Management</a></div>",
                        getCurrentRole(exchange)));
            }
            return;
        }

        String success = "1".equals(parseQuery(exchange.getRequestURI().getRawQuery()).get("success"))
                ? "<div class='success'>Saved successfully.</div>" : "";

        List<Patient> patients = safePatients();
        List<Caregiver> dbCaregivers = safeCaregivers();
        List<CarePlan> plans = safeCarePlans();
        List<FamilyMember> members = safeFamilyMembers();

        StringBuilder html = new StringBuilder();
        html.append("<div class='hero'><span class='badge'>MANAGEMENT</span><h1>CareBridge Management</h1>" +
                        "<p>Create and connect patients, caregivers, care plans, tasks, observations, alerts and family members directly from the website.</p></div>")
                .append(success);

        html.append("<div class='card'><h2>Add Patient</h2><form method='post' action='/manage'>" +
                "<input type='hidden' name='action' value='addPatient'><div class='form-grid'>" +
                field("Patient ID", "patientId", "number", "") +
                field("Name", "name", "text", "") +
                field("Email", "email", "email", "") +
                field("Date of Birth", "dateOfBirth", "date", "") +
                field("Emergency Contact", "emergencyContact", "text", "") +
                "</div><label>Caregiver</label><select name='caregiverId'><option value='-1'>No caregiver</option>" +
                caregiverOptionsFrom(dbCaregivers, -1) + "</select><button type='submit'>Add Patient</button></form></div>");

        html.append("<div class='card'><h2>Add Caregiver</h2><form method='post' action='/manage'>" +
                "<input type='hidden' name='action' value='addCaregiver'><div class='form-grid'>" +
                field("Caregiver ID", "caregiverId", "number", "") + field("Name", "name", "text", "") +
                field("Email", "email", "email", "") + field("Phone", "phone", "text", "") +
                "</div><button type='submit'>Add Caregiver</button></form></div>");

        html.append("<div class='card'><h2>Add Care Plan</h2><form method='post' action='/manage'>" +
                "<input type='hidden' name='action' value='addCarePlan'><div class='form-grid'>" +
                field("Care Plan ID", "carePlanId", "number", "") + field("Plan Name", "planName", "text", "") +
                "</div><label>Description</label><textarea name='description' required></textarea><button type='submit'>Add Care Plan</button></form></div>");

        html.append("<div class='card'><h2>Assign Care Plan to Patient</h2><form method='post' action='/manage'>" +
                "<input type='hidden' name='action' value='assignCarePlan'><div class='form-grid'><div><label>Patient</label><select name='patientId' required>" +
                patientOptions(patients) + "</select></div><div><label>Care Plan</label><select name='carePlanId' required>" + carePlanOptions(plans) +
                "</select></div></div><button type='submit'>Assign Care Plan</button></form></div>");

        html.append("<div class='card'><h2>Add Task</h2><form method='post' action='/manage'><input type='hidden' name='action' value='addTask'>" +
                "<div class='form-grid'><div><label>Care Plan</label><select name='carePlanId' required>" + carePlanOptions(plans) + "</select></div>" +
                field("Task ID", "taskId", "number", "") + field("Title", "title", "text", "") + field("Description", "description", "text", "") +
                field("Date", "date", "date", "") + field("Time", "time", "time", "") +
                "<div><label>Type</label><select name='taskType'><option value='GENERAL'>General</option><option value='MEDICATION'>Medication</option><option value='VITAL'>Vital Check</option><option value='EXERCISE'>Exercise</option><option value='APPOINTMENT'>Appointment</option></select></div>" +
                "<div><label>Priority</label><select name='priority'><option>LOW</option><option selected>MEDIUM</option><option>HIGH</option><option>CRITICAL</option></select></div>" +
                field("Medication Name", "medicationName", "text", "") + field("Dosage", "dosage", "text", "") + field("Vital Type", "vitalType", "text", "") +
                field("Duration Minutes", "durationMinutes", "number", "0") + field("Exercise Type", "exerciseType", "text", "") +
                field("Appointment Type", "appointmentType", "text", "") + field("Location", "location", "text", "") +
                field("Doctor ID", "doctorId", "number", "0") + field("Doctor Name", "doctorName", "text", "") + field("Doctor Email", "doctorEmail", "email", "") + field("Specialization", "specialization", "text", "") +
                "</div><button type='submit'>Add Task</button></form></div>");

        html.append("<div class='card'><h2>Assign Task to Caregiver</h2><form method='post' action='/manage'><input type='hidden' name='action' value='assignTask'><div class='form-grid'>" +
                "<div><label>Task ID</label><input type='number' name='taskId' required></div><div><label>Caregiver</label><select name='caregiverId' required>" + caregiverOptionsFrom(dbCaregivers, -1) +
                "</select></div></div><button type='submit'>Assign Task</button></form></div>");

        html.append("<div class='card'><h2>Add Health Observation</h2><form method='post' action='/manage'><input type='hidden' name='action' value='addObservation'><div class='form-grid'>" +
                field("Observation ID", "observationId", "number", "") + field("Patient ID", "observationPatientId", "number", "") + field("Type", "observationType", "text", "") +
                field("Value", "value", "number", "0") + field("Unit", "unit", "text", "") + field("Notes", "notes", "text", "") +
                "</div><button type='submit'>Add Observation</button></form></div>");

        html.append("<div class='card'><h2>Add Alert</h2><form method='post' action='/manage'><input type='hidden' name='action' value='addAlert'><div class='form-grid'>" +
                field("Alert ID", "alertId", "number", "") + field("Patient ID", "alertPatientId", "number", "") + field("Message", "message", "text", "") +
                "<div><label>Severity</label><select name='severity'><option>LOW</option><option selected>MEDIUM</option><option>HIGH</option><option>CRITICAL</option></select></div>" +
                "</div><button type='submit'>Add Alert</button></form></div>");

        html.append("<div class='card'><h2>Add Family Member</h2><form method='post' action='/manage'><input type='hidden' name='action' value='addFamily'><div class='form-grid'>" +
                field("Family ID", "familyId", "number", "") + field("Name", "familyName", "text", "") + field("Email", "familyEmail", "email", "") +
                field("Relationship", "relationship", "text", "") + field("Phone", "familyPhone", "text", "") +
                "</div><button type='submit'>Add Family Member</button></form></div>");

        html.append("<div class='card'><h2>Link Family Member to Patient</h2><form method='post' action='/manage'><input type='hidden' name='action' value='linkFamily'><div class='form-grid'>" +
                "<div><label>Patient</label><select name='patientId' required>" + patientOptions(patients) + "</select></div>" +
                "<div><label>Family Member</label><select name='familyId' required>" + familyOptions(members) + "</select></div></div><button type='submit'>Link Family Member</button></form></div>");

        html.append("<div class='card'><h2>Family Permissions</h2><form method='post' action='/manage'><input type='hidden' name='action' value='permission'><div class='form-grid'>" +
                "<div><label>Family Member</label><select name='familyId' required>" + familyOptions(members) + "</select></div>" +
                "<div><label>Permission</label><select name='permission'><option>VIEW_PATIENT</option><option>VIEW_CARE_PLAN</option><option>VIEW_TASKS</option><option>VIEW_VITALS</option><option>VIEW_ALERTS</option></select></div>" +
                "<div><label>Action</label><select name='permissionAction'><option value='grant'>Grant</option><option value='revoke'>Revoke</option></select></div></div><button type='submit'>Update Permission</button></form></div>");

        html.append("<div class='card'><h2>Current Records</h2><div class='grid'>" +
                statCard("Patients", String.valueOf(patients.size()), "Stored patients") +
                statCard("Caregivers", String.valueOf(dbCaregivers.size()), "Stored caregivers") +
                statCard("Care Plans", String.valueOf(plans.size()), "Stored care plans") +
                statCard("Family Members", String.valueOf(members.size()), "Stored family members") +
                "</div></div>");

        sendHtml(exchange, page("Management", html.toString(), getCurrentRole(exchange)));
    }

    private static String field(String label, String name, String type, String value) {
        return "<div><label>" + safe(label) + "</label><input type='" + safe(type) + "' name='" + safe(name) + "' value='" + safe(value) + "' required></div>";
    }

    private static List<Patient> safePatients() {
        try { return patientRepository.findAll(); } catch (Exception e) { return new ArrayList<>(); }
    }

    private static List<Caregiver> safeCaregivers() {
        try { return caregiverRepository.findAll(); } catch (Exception e) { return new ArrayList<>(); }
    }

    private static List<CarePlan> safeCarePlans() {
        try { return carePlanRepository.findAll(); } catch (Exception e) { return new ArrayList<>(); }
    }

    private static List<FamilyMember> safeFamilyMembers() {
        try {
            List<FamilyMember> list = familyMemberRepository.findAll();
            for (FamilyMember member : list) {
                familyAccessService.registerFamilyMember(member);
                for (FamilyPermission permission : familyPermissionRepository.findPermissions(member.getId())) {
                    familyAccessService.grantPermission(member, permission);
                }
            }
            return list;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private static String patientOptions(List<Patient> list) {
        StringBuilder b = new StringBuilder();
        for (Patient p : list) b.append("<option value='").append(p.getId()).append("'>").append(safe(p.getName())).append(" (#").append(p.getId()).append(")</option>");
        return b.toString();
    }

    private static String carePlanOptions(List<CarePlan> list) {
        StringBuilder b = new StringBuilder();
        for (CarePlan p : list) b.append("<option value='").append(p.getCarePlanId()).append("'>").append(safe(p.getPlanName())).append(" (#").append(p.getCarePlanId()).append(")</option>");
        return b.toString();
    }

    private static String caregiverOptionsFrom(List<Caregiver> list, int selected) {
        StringBuilder b = new StringBuilder();
        for (Caregiver c : list) b.append("<option value='").append(c.getId()).append("'").append(c.getId() == selected ? " selected" : "").append(">")
                .append(safe(c.getName())).append(" (#").append(c.getId()).append(")</option>");
        return b.toString();
    }

    private static String familyOptions(List<FamilyMember> list) {
        StringBuilder b = new StringBuilder();
        for (FamilyMember m : list) b.append("<option value='").append(m.getId()).append("'>").append(safe(m.getName())).append(" (#").append(m.getId()).append(")</option>");
        return b.toString();
    }

    private static void addPatientFromWeb(Map<String, String> f) {
        int id = parseInt(f.get("patientId"), -1);
        String dob = toDisplayDate(f.get("dateOfBirth"));
        Patient patient = new Patient(id, f.get("name"), f.get("email"), dob, f.get("emergencyContact"));
        patientService.addPatient(patient);
        int caregiverId = parseInt(f.get("caregiverId"), -1);
        if (caregiverId > 0) {
            Caregiver c = caregiverRepository.findById(caregiverId);
            if (c == null) throw new IllegalArgumentException("Caregiver not found.");
            patientService.assignCaregiver(patient, c);
        }
        auditLogService.record(0, id, "SYSTEM", "CREATE_PATIENT", "Created patient from website");
    }

    private static void addCaregiverFromWeb(Map<String, String> f) {
        int id = parseInt(f.get("caregiverId"), -1);
        Caregiver c = new Caregiver(id, f.get("name"), f.get("email"), f.get("phone"));
        if (caregiverRepository.existsById(id)) throw new IllegalArgumentException("Caregiver ID already exists.");
        caregiverRepository.save(c);
        if (caregivers.stream().noneMatch(x -> x.getId() == id)) caregivers.add(c);
        auditLogService.record(id, 0, "CAREGIVER", "CREATE_CAREGIVER", "Created caregiver from website");
    }

    private static void addCarePlanFromWeb(Map<String, String> f) {
        int id = parseInt(f.get("carePlanId"), -1);
        carePlanServiceCreate(id, f.get("planName"), f.get("description"));
        auditLogService.record(0, 0, "SYSTEM", "CREATE_CARE_PLAN", "Created care plan from website");
    }

    private static void carePlanServiceCreate(int id, String name, String description) {
        new com.carebridge.service.CarePlanService().createCarePlan(id, name, description);
    }

    private static void assignCarePlanFromWeb(Map<String, String> f) {
        int patientId = parseInt(f.get("patientId"), -1);
        int planId = parseInt(f.get("carePlanId"), -1);
        if (patientRepository.findById(patientId) == null) throw new IllegalArgumentException("Patient not found.");
        if (carePlanRepository.findById(planId) == null) throw new IllegalArgumentException("Care plan not found.");
        String sql = "INSERT INTO patient_care_plans (patient_id, care_plan_id) VALUES (?, ?)";
        try (Connection connection = DatabaseConnection.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, patientId);
            statement.setInt(2, planId);
            statement.executeUpdate();
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) throw new IllegalArgumentException("This care plan is already assigned to the patient.");
            throw new RuntimeException("Failed to assign care plan: " + e.getMessage(), e);
        }
    }

    private static void addTaskFromWeb(Map<String, String> f) {
        int planId = parseInt(f.get("carePlanId"), -1);
        if (carePlanRepository.findById(planId) == null) throw new IllegalArgumentException("Care plan not found.");
        int id = parseInt(f.get("taskId"), -1);
        String title = f.get("title");
        String description = f.get("description");
        String date = toDisplayDate(f.get("date"));
        String time = f.getOrDefault("time", "00:00");
        TaskPriority priority = TaskPriority.valueOf(f.getOrDefault("priority", "MEDIUM").toUpperCase());
        String type = f.getOrDefault("taskType", "GENERAL").toUpperCase();
        Task task;
        switch (type) {
            case "MEDICATION" -> task = new MedicationTask(id, title, description, date, time, f.get("medicationName"), f.get("dosage"), priority);
            case "VITAL" -> task = new VitalCheckTask(id, title, description, date, time, f.get("vitalType"), priority);
            case "EXERCISE" -> task = new ExerciseTask(id, title, description, date, time, parseInt(f.get("durationMinutes"), 0), f.get("exerciseType"), priority);
            case "APPOINTMENT" -> {
                int doctorId = parseInt(f.get("doctorId"), 0);
                Doctor doctor = doctorId > 0 ? new Doctor(doctorId, f.get("doctorName"), f.get("doctorEmail"), f.get("specialization")) : null;
                task = new AppointmentTask(id, title, description, date, time, doctor, f.get("appointmentType"), f.get("location"), priority);
            }
            default -> task = new Task(id, title, description, date, time, priority) { public String getTaskType() { return "GENERAL"; } };
        }
        if (taskRepository.existsById(id)) throw new IllegalArgumentException("Task ID already exists.");
        taskRepository.save(planId, task);
    }

    private static void assignTaskFromWeb(Map<String, String> f) {
        Task task = taskRepository.findById(parseInt(f.get("taskId"), -1));
        Caregiver caregiver = caregiverRepository.findById(parseInt(f.get("caregiverId"), -1));
        if (task == null) throw new IllegalArgumentException("Task not found.");
        if (caregiver == null) throw new IllegalArgumentException("Caregiver not found.");
        assignmentService.reassignTask(task, caregiver);
    }

    private static void addObservationFromWeb(Map<String, String> f) {
        int id = parseInt(f.get("observationId"), -1);
        int patientId = parseInt(f.get("observationPatientId"), -1);
        if (patientRepository.findById(patientId) == null) throw new IllegalArgumentException("Patient not found.");
        observationService.addObservation(new HealthObservation(id, patientId, f.get("observationType"), parseDouble(f.get("value"), 0), f.get("unit"), f.get("notes")));
    }

    private static void addAlertFromWeb(Map<String, String> f) {
        int id = parseInt(f.get("alertId"), -1);
        int patientId = parseInt(f.get("alertPatientId"), -1);
        if (patientRepository.findById(patientId) == null) throw new IllegalArgumentException("Patient not found.");
        AlertSeverity severity = AlertSeverity.valueOf(f.getOrDefault("severity", "MEDIUM").toUpperCase());
        alertService.createAlert(id, patientId, f.get("message"), severity);
    }

    private static void addFamilyFromWeb(Map<String, String> f) {
        int id = parseInt(f.get("familyId"), -1);
        FamilyMember member = new FamilyMember(id, f.get("familyName"), f.get("familyEmail"), f.get("relationship"), f.get("familyPhone"));
        if (familyMemberRepository.existsById(id)) throw new IllegalArgumentException("Family member ID already exists.");
        familyMemberRepository.save(member);
        familyAccessService.registerFamilyMember(member);
        if (familyMembers.stream().noneMatch(x -> x.getId() == id)) familyMembers.add(member);
    }

    private static void linkFamilyFromWeb(Map<String, String> f) {
        int patientId = parseInt(f.get("patientId"), -1);
        int familyId = parseInt(f.get("familyId"), -1);
        if (patientRepository.findById(patientId) == null) throw new IllegalArgumentException("Patient not found.");
        if (familyMemberRepository.findById(familyId) == null) throw new IllegalArgumentException("Family member not found.");
        String sql = "INSERT INTO patient_family_members (patient_id, family_member_id) VALUES (?, ?)";
        try (Connection connection = DatabaseConnection.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, patientId);
            statement.setInt(2, familyId);
            statement.executeUpdate();
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) throw new IllegalArgumentException("This family member is already linked to the patient.");
            throw new RuntimeException("Failed to link family member: " + e.getMessage(), e);
        }
    }

    private static void permissionFromWeb(Map<String, String> f) {
        FamilyMember member = familyMemberRepository.findById(parseInt(f.get("familyId"), -1));
        if (member == null) throw new IllegalArgumentException("Family member not found.");
        FamilyPermission permission = FamilyPermission.valueOf(f.get("permission"));
        if ("grant".equals(f.get("permissionAction"))) {
            familyAccessService.grantPermission(member, permission);
            familyPermissionRepository.grant(member.getId(), permission);
        } else {
            familyAccessService.revokePermission(member, permission);
            familyPermissionRepository.revoke(member.getId(), permission);
        }
    }

    private static String toDisplayDate(String htmlDate) {
        if (htmlDate == null || htmlDate.isBlank()) throw new IllegalArgumentException("Date is required.");
        return LocalDate.parse(htmlDate, DateTimeFormatter.ISO_LOCAL_DATE).format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));
    }

    private static String caregiverPanel(
            Patient patient
    ) {

        Caregiver caregiver = null;

        try {

            caregiver =
                    patientService.getAssignedCaregiver(
                            patient
                    );

        } catch (Exception ignored) {
        }

        if (caregiver == null) {

            return

                    "<div class='empty'>" +
                            "<strong>No caregiver assigned</strong>" +
                            "<p>This patient currently has no assigned caregiver.</p>" +
                            "</div>";
        }

        return

                "<div class='caregiver-panel'>" +

                        "<div class='avatar'>" +
                        initials(caregiver.getName()) +
                        "</div>" +

                        "<div>" +

                        "<h3>" +
                        safe(caregiver.getName()) +
                        "</h3>" +

                        "<p>ID: " +
                        caregiver.getId() +
                        "</p>" +

                        "<p>" +
                        safe(caregiver.getEmail()) +
                        "</p>" +

                        "<p>" +
                        safe(caregiver.getPhoneNumber()) +
                        "</p>" +

                        "</div>" +

                        "</div>";
    }

    private static String caregiverCards() {

        StringBuilder html =
                new StringBuilder(
                        "<div class='grid'>"
                );

        for (Caregiver caregiver : caregivers) {

            html.append(

                    "<div class='caregiver-card'>" +

                            "<div class='avatar'>" +
                            initials(caregiver.getName()) +
                            "</div>" +

                            "<h3>" +
                            safe(caregiver.getName()) +
                            "</h3>" +

                            "<p>ID: " +
                            caregiver.getId() +
                            "</p>" +

                            "<p>" +
                            safe(caregiver.getEmail()) +
                            "</p>" +

                            "<p>" +
                            safe(caregiver.getPhoneNumber()) +
                            "</p>" +

                            "</div>"
            );
        }

        return html
                .append("</div>")
                .toString();
    }

    private static String caregiverTaskSummary(
            Patient patient
    ) {

        List<Task> tasks =
                getPatientTasks(patient);

        StringBuilder html =
                new StringBuilder();

        boolean any = false;

        for (Caregiver caregiver : caregivers) {

            List<Task> assigned =
                    assignmentService.getTasksForCaregiver(
                            caregiver,
                            tasks
                    );

            if (assigned.isEmpty()) {
                continue;
            }

            any = true;

            html.append(

                    "<div class='assignment-group'>" +

                            "<div class='section-header'>" +

                            "<h3>" +
                            safe(caregiver.getName()) +
                            "</h3>" +

                            "<span class='badge'>" +
                            assigned.size() +
                            " task(s)" +
                            "</span>" +

                            "</div>"
            );

            for (Task task : assigned) {

                html.append(

                        "<div class='mini-task'>" +

                                "<strong>" +
                                safe(task.getTitle()) +
                                "</strong>" +

                                statusBadge(
                                        task.getStatus()
                                ) +

                                "</div>"
                );
            }

            html.append("</div>");
        }

        if (!any) {

            html.append(

                    "<div class='empty'>" +
                            "<strong>No assigned tasks</strong>" +
                            "<p>Tasks can be assigned from Task Management.</p>" +
                            "</div>"
            );
        }

        return html.toString();
    }

    private static String taskTable(
            List<Task> tasks,
            int patientId,
            String role
    ) {

        if (
                tasks == null ||
                        tasks.isEmpty()
        ) {

            return

                    "<div class='empty'>" +
                            "<strong>No tasks found</strong>" +
                            "<p>Try changing your search or filters.</p>" +
                            "</div>";
        }

        StringBuilder html =
                new StringBuilder(
                        "<div class='task-list'>"
                );

        for (Task task : tasks) {

            Caregiver assigned =
                    assignmentService.getAssignedCaregiver(
                            task
                    );

            String status =
                    task.getStatus() == null
                            ? ""
                            : task.getStatus().name();

            html.append(

                    "<div class='task-card'>" +

                            "<div class='task-main'>" +

                            "<div class='task-title-row'>" +

                            "<h3>" +
                            safe(task.getTitle()) +
                            "</h3>" +

                            statusBadge(
                                    task.getStatus()
                            ) +

                            "</div>" +

                            "<p>" +
                            safe(task.getDescription()) +
                            "</p>" +

                            "<div class='task-meta'>" +

                            "<span>ID: " +
                            task.getTaskId() +
                            "</span>" +

                            "<span>Date: " +
                            safe(task.getDate()) +
                            "</span>" +

                            "<span>Time: " +
                            safe(task.getTime()) +
                            "</span>" +

                            "<span>Priority: " +
                            safe(task.getPriority()) +
                            "</span>" +

                            "<span>Caregiver: " +

                            (
                                    assigned == null
                                            ? "Unassigned"
                                            : safe(
                                            assigned.getName()
                                    )
                            ) +

                            "</span>" +

                            "</div>" +

                            "</div>" +

                            "<div class='task-actions'>"
            );

            if (
                    "PATIENT".equals(role) ||
                            "CAREGIVER".equals(role)
            ) {

                html.append(

                        "<form method='post' action='/tasks'>" +

                                "<input type='hidden' name='taskId' value='" +
                                task.getTaskId() +
                                "'>" +

                                "<select name='status'>" +

                                option(
                                        "PENDING",
                                        status
                                ) +

                                option(
                                        "COMPLETED",
                                        status
                                ) +

                                option(
                                        "MISSED",
                                        status
                                ) +

                                "</select>" +

                                "<button class='button small' type='submit'>" +
                                "Update" +
                                "</button>" +

                                "</form>"
                );
            }

            if (
                    "PATIENT".equals(role) ||
                            "CAREGIVER".equals(role)
            ) {

                html.append(

                        "<form method='post' action='/assign-task'>" +

                                "<input type='hidden' name='taskId' value='" +
                                task.getTaskId() +
                                "'>" +

                                "<select name='caregiverId' required>" +

                                "<option value=''>" +
                                "Assign caregiver" +
                                "</option>" +

                                caregiverOptions(
                                        assigned == null
                                                ? -1
                                                : assigned.getId()
                                ) +

                                "</select>" +

                                "<button class='button small' type='submit'>" +
                                "Assign" +
                                "</button>" +

                                "</form>" +

                                "<form method='post' action='/assign-task'>" +

                                "<input type='hidden' name='taskId' value='" +
                                task.getTaskId() +
                                "'>" +

                                "<input type='hidden' name='caregiverId' value='-1'>" +

                                "<button class='button danger small' type='submit'>" +
                                "Unassign" +
                                "</button>" +

                                "</form>"
                );
            }

            html.append(
                    "</div>" +
                            "</div>"
            );
        }

        return html
                .append("</div>")
                .toString();
    }

    private static List<Task> getPatientTasks(Patient patient) {
        if (patient == null) return new ArrayList<>();
        try {
            CarePlan carePlan = loadPatientCarePlan(patient);
            if (carePlan == null) return new ArrayList<>();
            List<Task> tasks = taskRepository.findByCarePlanId(carePlan.getCarePlanId());
            return tasks == null ? new ArrayList<>() : tasks;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private static CarePlan loadPatientCarePlan(Patient patient) {
        if (patient == null) return null;
        if (patient.getCarePlan() != null) return patient.getCarePlan();
        String sql = "SELECT care_plan_id FROM patient_care_plans WHERE patient_id = ? ORDER BY care_plan_id LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, patient.getId());
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    CarePlan plan = carePlanRepository.findById(rs.getInt("care_plan_id"));
                    patient.setCarePlan(plan);
                    return plan;
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static Task findTaskForPatient(int taskId, int patientId) {
        try {
            Task task = taskRepository.findById(taskId);
            Patient patient = patientService.findPatientById(patientId);
            CarePlan plan = loadPatientCarePlan(patient);
            if (task == null || plan == null) return null;
            return taskRepository.findByCarePlanId(plan.getCarePlanId()).stream()
                    .anyMatch(t -> t.getTaskId() == taskId) ? task : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static Caregiver findCaregiver(int caregiverId) {
        for (Caregiver caregiver : caregivers) {
            if (caregiver.getId() == caregiverId) return caregiver;
        }
        return null;
    }

    private static FamilyMember findFamilyMember(int memberId) {
        for (FamilyMember member : familyMembers) {
            if (member.getId() == memberId) return member;
        }
        return null;
    }

    private static int getAssignedPatientCaregiverId(Patient patient) {
        if (patient == null) return -1;
        try {
            Caregiver caregiver = patientService.getAssignedCaregiver(patient);
            return caregiver == null ? -1 : caregiver.getId();
        } catch (Exception e) {
            return -1;
        }
    }

    private static String getCaregiverName(Patient patient) {
        if (patient == null) return "Unassigned";
        try {
            Caregiver caregiver = patientService.getAssignedCaregiver(patient);
            return caregiver == null ? "Unassigned" : safe(caregiver.getName());
        } catch (Exception e) {
            return "Unassigned";
        }
    }

    private static String caregiverOptions(int selectedId) {
        StringBuilder html = new StringBuilder();
        for (Caregiver caregiver : caregivers) {
            html.append("<option value='")
                    .append(caregiver.getId())
                    .append("'")
                    .append(caregiver.getId() == selectedId ? " selected" : "")
                    .append(">")
                    .append(safe(caregiver.getName()))
                    .append("</option>");
        }
        return html.toString();
    }

    private static String taskPreview(List<Task> tasks, int patientId) {
        if (tasks == null || tasks.isEmpty()) {
            return "<p class='muted'>No tasks found.</p>";
        }
        StringBuilder html = new StringBuilder("<div class='list'>");
        int count = 0;
        for (Task task : tasks) {
            if (count++ >= 5) break;
            html.append("<div class='list-row'><div><strong>")
                    .append(safe(task.getTitle()))
                    .append("</strong><br><span class='muted'>")
                    .append(safe(task.getDate()))
                    .append(" ")
                    .append(safe(task.getTime()))
                    .append("</span></div><span>")
                    .append(statusBadge(task.getStatus()))
                    .append("</span></div>");
        }
        return html.append("</div>").toString();
    }

    private static String statCard(String label, String value, String description) {
        return "<div class='stat'><span class='muted'>" + safe(label) +
                "</span><strong>" + safe(value) + "</strong><span class='muted'>" +
                safe(description) + "</span></div>";
    }

    private static String statusBadge(TaskStatus status) {
        String value = status == null ? "UNKNOWN" : status.name();
        return "<span class='status " + safe(value.toLowerCase()) + "'>" +
                safe(value) + "</span>";
    }

    private static String initials(String name) {
        if (name == null || name.trim().isEmpty()) return "CB";
        String[] parts = name.trim().split("\\s+");
        StringBuilder result = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty()) result.append(Character.toUpperCase(part.charAt(0)));
            if (result.length() == 2) break;
        }
        return result.toString();
    }

    private static List<HealthObservation> safeObservations(int patientId) {
        try {
            List<HealthObservation> list = observationService.getObservationsForPatient(patientId);
            return list == null ? new ArrayList<>() : list;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private static List<Alert> safeAlerts(int patientId) {
        try {
            List<Alert> list = alertService.getAlertsForPatient(patientId);
            return list == null ? new ArrayList<>() : list;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private static List<Alert> safeUnresolvedAlerts(int patientId) {
        try {
            List<Alert> list = alertService.getUnresolvedAlerts(patientId);
            return list == null ? new ArrayList<>() : list;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private static List<TimelineEvent> safeTimeline(int patientId) {
        try {
            List<TimelineEvent> list = timelineService.getPatientTimeline(patientId);
            return list == null ? new ArrayList<>() : list;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private static String safe(Object value) {
        if (value == null) return "";
        return value.toString()
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private static String option(String value, String selected) {
        return "<option value='" + safe(value) + "'" +
                (value != null && value.equals(selected) ? " selected" : "") +
                ">" + safe(value) + "</option>";
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value == null ? "" : value.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private static double parseDouble(String value, double fallback) {
        try {
            return Double.parseDouble(value == null ? "" : value.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private static Map<String, String> parseForm(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        return parseQuery(body);
    }

    private static Map<String, String> parseQuery(String query) {
        Map<String, String> values = new HashMap<>();
        if (query == null || query.isBlank()) return values;
        for (String pair : query.split("&")) {
            if (pair.isEmpty()) continue;
            String[] parts = pair.split("=", 2);
            String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            String value = parts.length > 1
                    ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8)
                    : "";
            values.put(key, value);
        }
        return values;
    }

    private static void sendHtml(HttpExchange exchange, String html) throws IOException {
        byte[] data = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(200, data.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(data);
        }
    }

    private static void redirect(HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().set("Location", location);
        exchange.sendResponseHeaders(302, -1);
        exchange.close();
    }

    private static String page(String title, String content, String role) {
        String navigation = "";
        if (role != null && !role.isBlank()) {
            navigation = "<nav>" +
                    "<a href='/'>Dashboard</a>" +
                    "<a href='/patient'>Patient</a>" +
                    "<a href='/tasks'>Tasks</a>" +
                    "<a href='/health'>Health</a>" +
                    "<a href='/alerts'>Alerts</a>" +
                    "<a href='/timeline'>Timeline</a>" +
                    "<a href='/manage'>Management</a>" +
                    "<a href='/logout'>Logout</a>" +
                    "</nav>";
        }
        return "<!DOCTYPE html><html><head><meta charset='UTF-8'>" +
                "<meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
                "<title>" + safe(title) + " - CareBridge</title>" +
                "<style>" +
                "*{box-sizing:border-box}body{margin:0;font-family:Arial,sans-serif;background:#f5f7fb;color:#172033}" +
                ".top{background:#18233a;color:white;padding:18px 28px;display:flex;justify-content:space-between;align-items:center}" +
                ".brand{font-size:22px;font-weight:700}.role{font-size:12px;opacity:.8}" +
                "nav{background:white;padding:12px 28px;border-bottom:1px solid #e2e7ef;display:flex;gap:18px;flex-wrap:wrap}" +
                "nav a{color:#263653;text-decoration:none;font-weight:600}" +
                ".container{max-width:1180px;margin:28px auto;padding:0 18px}" +
                ".hero,.card{background:white;border:1px solid #e1e6ef;border-radius:14px;padding:24px;margin-bottom:18px;box-shadow:0 3px 12px rgba(20,30,50,.05)}" +
                ".hero h1{margin:8px 0 10px;font-size:32px}.hero p{color:#68758b}" +
                ".badge{display:inline-block;background:#e9eef8;color:#34476d;border-radius:999px;padding:6px 10px;font-size:11px;font-weight:700;letter-spacing:.08em}" +
                ".grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(220px,1fr));gap:16px}" +
                ".stat{background:#f8faff;border:1px solid #e2e8f3;border-radius:12px;padding:18px;display:flex;flex-direction:column;gap:8px}" +
                ".stat strong{font-size:28px}.muted{color:#718096}.button,button{display:inline-block;border:0;border-radius:8px;padding:10px 15px;background:#243b64;color:white;text-decoration:none;cursor:pointer;font-weight:600}" +
                ".button.small,button.small{padding:7px 10px;font-size:12px}.button.danger,button.danger{background:#a33b45}" +
                "input,select,textarea{width:100%;padding:10px;border:1px solid #cfd7e5;border-radius:8px;margin:5px 0 12px;background:white}" +
                "label{font-size:13px;font-weight:700}.form-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(200px,1fr));gap:12px}" +
                ".table-wrap{overflow:auto}.table{width:100%;border-collapse:collapse}.table th,.table td{padding:11px;border-bottom:1px solid #e6eaf0;text-align:left;vertical-align:top}" +
                ".status{display:inline-block;border-radius:999px;padding:5px 9px;font-size:11px;font-weight:700}.status.pending{background:#fff4d8}.status.completed{background:#dff6e7}.status.missed{background:#fde2e2}.status.cancelled{background:#eceff3}" +
                ".list{display:flex;flex-direction:column}.list-row{padding:13px 0;border-bottom:1px solid #e8ecf2;display:flex;justify-content:space-between;gap:15px}" +
                ".error{background:#fff0f0;border:1px solid #f0b7b7;color:#8c3030;padding:12px;border-radius:8px}.success{background:#edf9f1;border:1px solid #b8e0c2;color:#28643a;padding:12px;border-radius:8px}" +
                ".actions{display:flex;gap:8px;flex-wrap:wrap}.card h2,.card h3{margin-top:0}" +
                "@media(max-width:600px){.top{padding:16px}.container{margin:18px auto}.hero h1{font-size:26px}}" +
                "</style></head><body>" +
                "<div class='top'><div class='brand'>CareBridge</div>" +
                "<div class='role'>" + safe(role == null ? "" : role) + "</div></div>" +
                navigation +
                "<main class='container'>" + content + "</main>" +
                "</body></html>";
    }

}