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
import com.carebridge.service.NotificationScheduler;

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

    private static NotificationScheduler notificationScheduler;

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
        server.createContext("/api/notifications", WebServer::handleNotifications);

        server.setExecutor(null);

        notificationScheduler =
                new NotificationScheduler();

        notificationScheduler.start();

        Runtime.getRuntime().addShutdownHook(
                new Thread(() -> {
                    if (notificationScheduler != null) {
                        notificationScheduler.stop();
                    }
                    server.stop(0);
                })
        );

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

        if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            String html =
                    "<div class='hero'>" +
                            "<span class='badge'>SECURE ACCESS</span>" +
                            "<h1>CareBridge Login</h1>" +
                            "<p>Access your patient care dashboard.</p>" +
                            "</div>" +
                            "<div class='card login-card'>" +
                            "<h2>Sign In</h2>" +
                            "<form method='post' action='/login' class='login-form'>" +
                            "<label for='role'>Role</label>" +
                            "<select id='role' name='role' required>" +
                            "<option value=''>Select Role</option>" +
                            "<option value='PATIENT'>Patient</option>" +
                            "<option value='CAREGIVER'>Caregiver</option>" +
                            "<option value='FAMILY'>Family Member</option>" +
                            "</select>" +
                            "<label id='accountIdLabel' for='accountId'>Account ID</label>" +
                            "<input id='accountId' type='number' name='accountId' min='1' required>" +
                            "<label for='pin'>PIN</label>" +
                            "<input id='pin' type='password' name='pin' value='1234' required>" +
                            "<button class='button' type='submit'>Login</button>" +
                            "</form>" +
                            "<div class='demo-note'><strong>Demo Login</strong><br>" +
                            "Use PIN 1234 with a valid ID for the selected role.</div>" +
                            "</div>" +
                            "<script>" +
                            "document.addEventListener('DOMContentLoaded',function(){" +
                            "const role=document.getElementById('role');" +
                            "const label=document.getElementById('accountIdLabel');" +
                            "function updateLabel(){const r=role.value;" +
                            "label.textContent=r==='PATIENT'?'Patient ID':r==='CAREGIVER'?'Caregiver ID':r==='FAMILY'?'Family Member ID':'Account ID';}" +
                            "role.addEventListener('change',updateLabel);updateLabel();" +
                            "});" +
                            "</script>";

            sendHtml(exchange, page("Login", html, null));
            return;
        }

        Map<String, String> form = parseForm(exchange);
        String role = form.getOrDefault("role", "").trim().toUpperCase();
        int accountId = parseInt(form.get("accountId"), -1);
        String pin = form.getOrDefault("pin", "");

        if (accountId <= 0 || !"1234".equals(pin) ||
                !(role.equals("PATIENT") || role.equals("CAREGIVER") || role.equals("FAMILY"))) {
            sendHtml(exchange, page("Login Failed",
                    "<div class='card'><h2>Login Failed</h2><p>Enter a valid ID for the selected role and the demo PIN 1234.</p><a class='button' href='/login'>Try Again</a></div>", null));
            return;
        }

        int patientId = -1;
        String errorTitle = "Account Not Found";
        String errorMessage = "No account exists with ID " + accountId + " for the selected role.";

        if ("PATIENT".equals(role)) {
            Patient patient = patientRepository.findById(accountId);
            if (patient != null) patientId = patient.getId();
            errorTitle = "Patient Not Found";
            errorMessage = "No patient exists with ID " + accountId + ".";
        } else if ("CAREGIVER".equals(role)) {
            Caregiver caregiver = caregiverRepository.findById(accountId);
            if (caregiver == null) {
                caregiver = findCaregiver(accountId);
            }
            if (caregiver != null) {
                // Use a patient assigned to this caregiver as the dashboard context.
                for (Patient candidate : safePatients()) {
                    try {
                        Caregiver assigned = patientService.getAssignedCaregiver(candidate);
                        if (assigned != null && assigned.getId() == accountId) {
                            patientId = candidate.getId();
                            break;
                        }
                    } catch (Exception ignored) { }
                }
                if (patientId < 0) {
                    errorTitle = "No Patient Assigned";
                    errorMessage = "Caregiver ID " + accountId + " exists, but no patient is assigned to this caregiver yet. Assign a caregiver to a patient in Management first.";
                }
            } else {
                errorTitle = "Caregiver Not Found";
                errorMessage = "No caregiver exists with ID " + accountId + ".";
            }
        } else {
            FamilyMember member = familyMemberRepository.findById(accountId);
            if (member == null) {
                member = findFamilyMember(accountId);
            }
            if (member != null) {
                String sql = "SELECT patient_id FROM patient_family_members WHERE family_member_id = ? ORDER BY patient_id LIMIT 1";
                try (Connection connection = DatabaseConnection.getConnection();
                     PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setInt(1, accountId);
                    try (ResultSet rs = statement.executeQuery()) {
                        if (rs.next()) patientId = rs.getInt("patient_id");
                    }
                } catch (Exception ignored) { }
                if (patientId < 0) {
                    errorTitle = "Family Member Not Linked";
                    errorMessage = "Family Member ID " + accountId + " exists, but is not linked to a patient. Link this family member to a patient in CareBridge Management first.";
                }
            } else {
                errorTitle = "Family Member Not Found";
                errorMessage = "No family member exists with ID " + accountId + ".";
            }
        }

        if (patientId <= 0 || patientRepository.findById(patientId) == null) {
            String body = "<div class='card'><h2>" + safe(errorTitle) + "</h2><p>" +
                    safe(errorMessage) + "</p><a class='button' href='/login'>Try Again</a></div>";
            sendHtml(exchange, page(errorTitle, body, null));
            return;
        }

        String sessionId = UUID.randomUUID().toString();
        sessions.add(sessionId);
        sessionRoles.put(sessionId, role);
        sessionPatientIds.put(sessionId, patientId);

        exchange.getResponseHeaders().add("Set-Cookie",
                "CAREBRIDGE_SESSION=" + sessionId + "; Path=/; HttpOnly; SameSite=Lax");
        redirect(exchange, "/");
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

    private static void handleNotifications(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.getResponseHeaders().set("Allow", "GET");
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }

        String role = getCurrentRole(exchange);
        int patientId = getCurrentPatientId(exchange);
        if (role == null || patientId <= 0) {
            sendJson(exchange, 401, "{\"error\":\"Login required\"}");
            return;
        }

        String sql;
        if ("CAREGIVER".equalsIgnoreCase(role)) {
            // Caregiver sessions use an assigned patient as their dashboard context.
            // Scope results to the caregiver assigned to that patient.
            sql = "SELECT DISTINCT n.notification_id, n.message, n.created_at " +
                    "FROM notifications n " +
                    "JOIN tasks t ON n.task_id = t.task_id " +
                    "JOIN patient_care_plans pcp ON t.care_plan_id = pcp.care_plan_id " +
                    "JOIN patients p ON pcp.patient_id = p.patient_id " +
                    "WHERE n.recipient_role = 'CAREGIVER' " +
                    "AND p.caregiver_id = (SELECT p2.caregiver_id FROM patients p2 WHERE p2.patient_id = ?) " +
                    "ORDER BY n.created_at DESC LIMIT 30";
        } else {
            sql = "SELECT n.notification_id, n.message, n.created_at " +
                    "FROM notifications n " +
                    "JOIN tasks t ON n.task_id = t.task_id " +
                    "JOIN patient_care_plans pcp ON t.care_plan_id = pcp.care_plan_id " +
                    "WHERE n.recipient_role = 'PATIENT' AND pcp.patient_id = ? " +
                    "ORDER BY n.created_at DESC LIMIT 30";
        }

        StringBuilder json = new StringBuilder("{\"notifications\":[");
        boolean first = true;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, patientId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    if (!first) json.append(',');
                    first = false;
                    json.append("{\"id\":").append(rs.getInt("notification_id"))
                            .append(",\"message\":\"").append(jsonEscape(rs.getString("message")))
                            .append("\",\"createdAt\":\"")
                            .append(jsonEscape(String.valueOf(rs.getTimestamp("created_at"))))
                            .append("\"}");
                }
            }
            json.append("]}");
            sendJson(exchange, 200, json.toString());
        } catch (SQLException e) {
            System.err.println("Could not load notifications: " + e.getMessage());
            sendJson(exchange, 500, "{\"error\":\"Could not load notifications\"}");
        }
    }

    private static String jsonEscape(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\b", "\\b")
                .replace("\f", "\\f")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private static void sendJson(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    private static String desktopNotificationScript() {
        return "<script>(function(){" +
                "if(!('Notification' in window))return;" +
                "const shown=new Set();let initialized=false;let permissionAsked=false;" +
                "async function poll(){try{" +
                "const response=await fetch('/api/notifications',{cache:'no-store',credentials:'same-origin'});" +
                "if(!response.ok)return;const data=await response.json();" +
                "if(!Array.isArray(data.notifications))return;" +
                "if(!initialized){data.notifications.forEach(function(item){shown.add(String(item.id));});initialized=true;return;}" +
                "for(const item of data.notifications){const id=String(item.id);if(shown.has(id))continue;shown.add(id);" +
                "if(Notification.permission==='granted'){new Notification('CareBridge',{body:item.message,tag:'carebridge-'+id});}}" +
                "}catch(error){console.debug('CareBridge notification polling failed',error);}}" +
                "function askPermission(){if(permissionAsked)return;permissionAsked=true;" +
                "if(Notification.permission==='default'){Notification.requestPermission().then(function(){poll();});}}" +
                "window.addEventListener('click',askPermission,{once:true});" +
                "window.addEventListener('keydown',askPermission,{once:true});" +
                "poll();window.setInterval(poll,10000);})();</script>";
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
        String role = getCurrentRole(exchange);
        if (role == null) {
            redirect(exchange, "/login");
            return;
        }
        if (!"CAREGIVER".equalsIgnoreCase(role)) {
            sendHtml(exchange, page(
                    "Access Denied",
                    "<div class='card'><h2>Access Denied</h2><p>Management is available only to caregivers.</p><a class='button' href='/'>Back to Dashboard</a></div>",
                    role
            ));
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
                field("Phone", "phone", "text", "") +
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
        patient.setPhoneNumber(f.get("phone"));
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
        String safeRole = role == null ? "" : role;
        String activeTitle = title == null ? "" : title.toLowerCase();

        String navigation = "";
        if (!safeRole.isBlank()) {
            StringBuilder nav = new StringBuilder();
            nav.append("<aside class='sidebar'>")
                    .append("<div class='side-brand'>")
                    .append("<div class='logo-mark'>CB</div>")
                    .append("<div><div class='side-title'>CareBridge</div><div class='side-subtitle'>Patient Care Platform</div></div>")
                    .append("</div>")
                    .append("<div class='side-section'>MAIN</div>")
                    .append(navLink("/", "Dashboard", "dashboard", activeTitle))
                    .append(navLink("/patient", "Patient", "patient", activeTitle))
                    .append(navLink("/tasks", "Tasks", "tasks", activeTitle))
                    .append(navLink("/health", "Health", "health", activeTitle))
                    .append(navLink("/alerts", "Alerts", "alerts", activeTitle))
                    .append(navLink("/timeline", "Timeline", "timeline", activeTitle));

            if ("CAREGIVER".equalsIgnoreCase(safeRole)) {
                nav.append("<div class='side-section'>CAREGIVER</div>")
                        .append(navLink("/audit", "Audit", "audit", activeTitle))
                        .append(navLink("/manage", "Management", "management", activeTitle));
            }

            if ("FAMILY".equalsIgnoreCase(safeRole)) {
                nav.append("<div class='side-section'>FAMILY</div>")
                        .append(navLink("/family", "Family", "family", activeTitle));
            }

            nav.append("<div class='side-spacer'></div>")
                    .append("<div class='side-user'>")
                    .append("<div class='avatar'>").append(initials(safeRole)).append("</div>")
                    .append("<div><strong>").append(safe(safeRole)).append("</strong><span>Signed in</span></div>")
                    .append("</div>")
                    .append("<a class='logout-link' href='/logout'><span class='nav-icon'>↪</span>Logout</a>")
                    .append("</aside>");
            navigation = nav.toString();
        }

        String mobileNav = "";
        if (!safeRole.isBlank()) {
            StringBuilder mobile = new StringBuilder();
            mobile.append("<div class='mobile-nav'>")
                    .append(navLink("/", "Home", "dashboard", activeTitle))
                    .append(navLink("/tasks", "Tasks", "tasks", activeTitle))
                    .append(navLink("/health", "Health", "health", activeTitle))
                    .append(navLink("/alerts", "Alerts", "alerts", activeTitle));

            if ("CAREGIVER".equalsIgnoreCase(safeRole)) {
                mobile.append(navLink("/manage", "Manage", "management", activeTitle));
            } else if ("FAMILY".equalsIgnoreCase(safeRole)) {
                mobile.append(navLink("/family", "Family", "family", activeTitle));
            }

            mobile.append("</div>");
            mobileNav = mobile.toString();
        }

        String shellClass = safeRole.isBlank() ? "app-shell public-shell" : "app-shell";

        return "<!DOCTYPE html><html><head>" +
                "<meta charset='UTF-8'>" +
                "<meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
                "<meta name='theme-color' content='#0f766e'>" +
                "<title>" + safe(title) + " - CareBridge</title>" +
                "<style>" +

                "*{box-sizing:border-box}" +
                ":root{--primary:#0f766e;--primary-dark:#0b5f59;--primary-light:#e7f6f3;--accent:#14b8a6;--bg:#f4f7f9;--surface:#ffffff;--text:#17212b;--muted:#71808c;--border:#e1e8eb;--danger:#dc5b63;--warning:#d99a25;--success:#24945f;--shadow:0 8px 28px rgba(15,40,55,.07)}" +
                "html{scroll-behavior:smooth}" +
                "body{margin:0;background:var(--bg);color:var(--text);font-family:-apple-system,BlinkMacSystemFont,'SF Pro Display','SF Pro Text','Segoe UI',Arial,sans-serif;font-size:15px;line-height:1.55}" +
                "a{color:inherit}" +
                ".app-shell{min-height:100vh;display:flex}" +
                ".public-shell{display:block}" +

                ".sidebar{width:252px;min-height:100vh;position:fixed;left:0;top:0;bottom:0;background:#103b3a;color:#dceeed;padding:22px 16px;display:flex;flex-direction:column;z-index:50;box-shadow:4px 0 24px rgba(8,35,35,.08)}" +
                ".side-brand{display:flex;align-items:center;gap:12px;padding:4px 8px 24px;border-bottom:1px solid rgba(255,255,255,.1);margin-bottom:18px}" +
                ".logo-mark{width:42px;height:42px;border-radius:13px;background:linear-gradient(135deg,#22c7b3,#0f766e);display:flex;align-items:center;justify-content:center;color:white;font-size:14px;font-weight:800;box-shadow:0 7px 18px rgba(20,184,166,.22)}" +
                ".side-title{font-size:18px;font-weight:800;color:white;letter-spacing:-.02em}.side-subtitle{font-size:10px;color:#8fb6b3;margin-top:1px}" +
                ".side-section{font-size:10px;font-weight:800;letter-spacing:.12em;color:#719a97;padding:13px 11px 7px}" +
                ".sidebar a{text-decoration:none}" +
                ".nav-link{display:flex;align-items:center;gap:11px;padding:11px 12px;border-radius:10px;color:#b8d1cf;margin:3px 0;font-weight:600;transition:.18s ease}" +
                ".nav-link:hover{background:rgba(255,255,255,.08);color:white;transform:translateX(2px)}" +
                ".nav-link.active{background:#1b716d;color:white;box-shadow:inset 3px 0 #35d1be}" +
                ".nav-icon{width:21px;text-align:center;font-size:16px;opacity:.95}.side-spacer{flex:1}" +
                ".side-user{display:flex;align-items:center;gap:10px;padding:12px 9px;border-top:1px solid rgba(255,255,255,.1);border-bottom:1px solid rgba(255,255,255,.1);margin-bottom:8px}" +
                ".side-user strong{display:block;color:white;font-size:12px}.side-user span{display:block;color:#80a8a5;font-size:10px}" +
                ".avatar{width:34px;height:34px;border-radius:50%;background:#d9f4ef;color:#0f625d;display:flex;align-items:center;justify-content:center;font-weight:800;font-size:11px}" +
                ".logout-link{display:flex;gap:11px;align-items:center;padding:11px 12px;color:#9ab9b6;font-weight:600;border-radius:10px}.logout-link:hover{background:rgba(255,255,255,.07);color:white}" +

                ".topbar{position:fixed;left:252px;right:0;top:0;height:72px;background:rgba(255,255,255,.94);backdrop-filter:blur(14px);border-bottom:1px solid var(--border);display:flex;align-items:center;justify-content:space-between;padding:0 32px;z-index:40}" +
                ".topbar-title{font-size:13px;color:var(--muted);font-weight:600}.topbar-title strong{color:var(--text);font-size:15px;margin-right:8px}" +
                ".topbar-role{display:flex;align-items:center;gap:9px;background:#f0f7f6;border:1px solid #d8ece9;color:#17645f;border-radius:999px;padding:7px 12px;font-size:11px;font-weight:800}" +
                ".online-dot{width:7px;height:7px;background:#2eb67d;border-radius:50%;box-shadow:0 0 0 3px #dff5eb}" +

                ".content-wrap{margin-left:252px;padding-top:72px;width:calc(100% - 252px);min-height:100vh}" +
                ".container{max-width:1320px;margin:0 auto;padding:32px}" +
                ".mobile-nav{display:none}" +

                ".hero{background:linear-gradient(135deg,#0f5f5a 0%,#0f766e 55%,#159c8e 100%);color:white;border:0;border-radius:20px;padding:30px 32px;margin-bottom:22px;box-shadow:0 14px 35px rgba(15,118,110,.18);position:relative;overflow:hidden}" +
                ".hero:after{content:'';position:absolute;width:260px;height:260px;border-radius:50%;right:-80px;top:-120px;background:rgba(255,255,255,.07)}" +
                ".hero h1{position:relative;z-index:1;margin:5px 0 7px;font-size:31px;line-height:1.2;letter-spacing:-.035em}.hero p{position:relative;z-index:1;color:#c9e9e6;margin:0;max-width:720px}" +
                ".badge{display:inline-flex;align-items:center;background:rgba(255,255,255,.14);border:1px solid rgba(255,255,255,.2);color:white;border-radius:999px;padding:5px 10px;font-size:10px;font-weight:800;letter-spacing:.09em}" +

                ".card{background:var(--surface);border:1px solid var(--border);border-radius:16px;padding:22px;margin-bottom:18px;box-shadow:var(--shadow)}" +
                ".card h2,.card h3{margin:0 0 14px;letter-spacing:-.02em}.card h2{font-size:20px}.card h3{font-size:16px}.card p{color:var(--muted)}" +
                ".grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(220px,1fr));gap:16px}.grid-4{grid-template-columns:repeat(4,1fr)}.grid-3{grid-template-columns:repeat(3,1fr)}" +
                ".stat{background:var(--surface);border:1px solid var(--border);border-radius:15px;padding:18px;display:flex;flex-direction:column;gap:5px;min-height:115px;box-shadow:var(--shadow);position:relative;overflow:hidden}" +
                ".stat:before{content:'';position:absolute;left:0;top:0;bottom:0;width:4px;background:var(--accent)}" +
                ".stat strong{font-size:28px;line-height:1.1;letter-spacing:-.04em}.muted{color:var(--muted);font-size:12px}" +

                ".section-head{display:flex;justify-content:space-between;align-items:center;gap:12px;margin:26px 0 13px}.section-head h2,.section-head h3{margin:0}.section-head .muted{font-size:12px}" +
                ".actions{display:flex;gap:8px;flex-wrap:wrap;align-items:center}" +
                ".button,button{display:inline-flex;align-items:center;justify-content:center;gap:7px;border:0;border-radius:9px;padding:10px 15px;background:var(--primary);color:white;text-decoration:none;cursor:pointer;font:inherit;font-size:13px;font-weight:750;transition:.18s ease;box-shadow:0 4px 12px rgba(15,118,110,.13)}" +
                ".button:hover,button:hover{background:var(--primary-dark);transform:translateY(-1px);box-shadow:0 7px 16px rgba(15,118,110,.18)}" +
                ".button.secondary,button.secondary{background:#eef3f4;color:#34505a;box-shadow:none}.button.secondary:hover,button.secondary:hover{background:#e1e9eb}" +
                ".button.danger,button.danger{background:var(--danger)}.button.warning,button.warning{background:var(--warning)}.button.small,button.small{padding:7px 10px;font-size:11px;box-shadow:none}" +

                "input,select,textarea{width:100%;padding:11px 12px;border:1px solid #d5dfe2;border-radius:9px;margin:5px 0 13px;background:white;color:var(--text);font:inherit;font-size:13px;outline:none;transition:.15s ease}" +
                "input:focus,select:focus,textarea:focus{border-color:#4ebdb1;box-shadow:0 0 0 3px rgba(20,184,166,.1)}textarea{min-height:100px;resize:vertical}" +
                "label{display:block;font-size:11px;font-weight:800;color:#42545c;margin-top:3px}.form-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(210px,1fr));gap:12px}.form-group{min-width:0}" +

                ".table-wrap{overflow:auto;border:1px solid var(--border);border-radius:12px}.table{width:100%;border-collapse:collapse;background:white}.table th{background:#f7fafb;color:#64757d;font-size:10px;text-transform:uppercase;letter-spacing:.07em}.table th,.table td{padding:12px 13px;border-bottom:1px solid #e9eef0;text-align:left;vertical-align:middle}.table tr:last-child td{border-bottom:0}.table tbody tr:hover{background:#fbfdfd}" +
                ".status{display:inline-flex;align-items:center;border-radius:999px;padding:5px 9px;font-size:10px;font-weight:800;letter-spacing:.03em}.status.pending{background:#fff5d9;color:#966711}.status.completed{background:#e2f7eb;color:#1d7a4d}.status.missed{background:#fde7e8;color:#a33e45}.status.cancelled{background:#edf0f2;color:#65737b}" +
                ".priority-high{color:#b13d46;font-weight:800}.priority-medium{color:#a06d13;font-weight:800}.priority-low{color:#2d7a58;font-weight:800}" +

                ".list{display:flex;flex-direction:column}.list-row{padding:14px 0;border-bottom:1px solid #e8edef;display:flex;justify-content:space-between;align-items:center;gap:15px}.list-row:last-child{border-bottom:0}.list-title{font-weight:750;font-size:13px}.list-meta{font-size:11px;color:var(--muted);margin-top:2px}" +
                ".alert-card{border-left:4px solid var(--warning);background:#fffdf7}.alert-card.danger{border-left-color:var(--danger)}.alert-card.success{border-left-color:var(--success)}" +
                ".timeline{position:relative;padding-left:25px}.timeline:before{content:'';position:absolute;left:7px;top:7px;bottom:7px;width:2px;background:#dbe9e7}.timeline-item{position:relative;padding:0 0 20px 17px}.timeline-item:before{content:'';position:absolute;left:-23px;top:5px;width:10px;height:10px;border-radius:50%;background:var(--accent);border:3px solid #dff5f1;box-sizing:content-box}" +
                ".timeline-title{font-weight:750}.timeline-time{font-size:10px;color:var(--muted)}" +

                ".error{background:#fff2f3;border:1px solid #f3c4c8;color:#973e47;padding:12px 14px;border-radius:10px;margin-bottom:15px}.success{background:#effaf4;border:1px solid #c5e9d2;color:#28734a;padding:12px 14px;border-radius:10px;margin-bottom:15px}" +
                ".empty-state{text-align:center;padding:36px 20px;color:var(--muted)}.empty-icon{font-size:30px;margin-bottom:7px}.empty-state strong{display:block;color:#41515a;margin-bottom:4px}" +
                ".login-shell{min-height:100vh;background:radial-gradient(circle at 15% 20%,#dff5f1 0,#f5faf9 28%,#eef4f5 100%);display:flex;align-items:center;justify-content:center;padding:25px}.login-card{width:min(440px,100%);padding:32px}.login-brand{text-align:center;margin-bottom:24px}.login-brand .logo-mark{margin:0 auto 12px}.login-brand h1{margin:0;font-size:27px;letter-spacing:-.04em}.login-brand p{margin:4px 0;color:var(--muted);font-size:12px}.demo-note{margin-top:15px;padding:12px;border-radius:10px;background:#f1f8f7;border:1px solid #d9ece9;color:#52706d;font-size:11px}" +
                ".management-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(260px,1fr));gap:15px}.management-card{padding:20px;border:1px solid var(--border);border-radius:15px;background:white;box-shadow:var(--shadow)}.management-card .manage-icon{width:40px;height:40px;border-radius:11px;background:var(--primary-light);color:var(--primary);display:flex;align-items:center;justify-content:center;font-weight:800;margin-bottom:12px}.management-card h3{margin-bottom:5px}.management-card p{font-size:12px;margin:0 0 14px;color:var(--muted)}" +
                ".public-shell .topbar{display:none}.public-shell .content-wrap{margin-left:0;width:100%;padding-top:0}" +
                ".public-shell .container{max-width:1180px}" +

                "@media(max-width:950px){.sidebar{width:220px}.topbar{left:220px}.content-wrap{margin-left:220px;width:calc(100% - 220px)}.grid-4{grid-template-columns:repeat(2,1fr)}.container{padding:25px}}" +
                "@media(max-width:720px){.sidebar{display:none}.topbar{left:0;height:62px;padding:0 16px}.content-wrap{margin-left:0;width:100%;padding-top:62px}.container{padding:18px 14px}.mobile-nav{display:flex;position:fixed;bottom:0;left:0;right:0;height:62px;background:rgba(255,255,255,.96);backdrop-filter:blur(12px);border-top:1px solid var(--border);z-index:100;justify-content:space-around;padding:5px}.mobile-nav .nav-link{flex:1;justify-content:center;flex-direction:column;gap:1px;padding:5px 3px;font-size:9px;color:#65757c;margin:0}.mobile-nav .nav-link.active{background:var(--primary-light);color:var(--primary);box-shadow:none}.mobile-nav .nav-icon{font-size:15px}.container{padding-bottom:78px}.grid-4,.grid-3{grid-template-columns:1fr 1fr}.hero{padding:24px 20px;border-radius:16px}.hero h1{font-size:26px}.section-head{align-items:flex-start;flex-direction:column}.topbar-title strong{font-size:13px}}" +
                "@media(max-width:480px){.grid-4,.grid-3{grid-template-columns:1fr}.card{padding:17px}.stat{min-height:100px}.stat strong{font-size:24px}.hero h1{font-size:23px}.button,button{width:auto}.form-grid{grid-template-columns:1fr}.topbar-role{padding:6px 9px}.topbar-title{display:none}}" +
                "</style></head><body>" +
                "<div class='" + shellClass + "'>" +
                navigation +
                "<div class='content-wrap'>" +
                "<header class='topbar'>" +
                "<div class='topbar-title'><strong>CareBridge</strong>" + safe(title) + "</div>" +
                "<div class='topbar-role'><span class='online-dot'></span>" + safe(safeRole) + "</div>" +
                "</header>" +
                "<main class='container'>" + content + "</main>" +
                "</div>" +
                mobileNav +
                "</div>" +
                (safeRole.isBlank() ? "" : desktopNotificationScript()) +
                "</body></html>";
    }

    private static String navLink(String href, String label, String icon, String activeTitle) {
        boolean active =
                ("dashboard".equals(icon) && (activeTitle.contains("dashboard") || activeTitle.equals("home"))) ||
                        ("patient".equals(icon) && activeTitle.contains("patient")) ||
                        ("tasks".equals(icon) && activeTitle.contains("task")) ||
                        ("health".equals(icon) && activeTitle.contains("health")) ||
                        ("alerts".equals(icon) && activeTitle.contains("alert")) ||
                        ("timeline".equals(icon) && activeTitle.contains("timeline")) ||
                        ("management".equals(icon) && activeTitle.contains("management")) ||
                        ("family".equals(icon) && activeTitle.contains("family")) ||
                        ("audit".equals(icon) && activeTitle.contains("audit"));

        String symbol;
        switch (icon) {
            case "dashboard": symbol = "⌂"; break;
            case "patient": symbol = "♙"; break;
            case "tasks": symbol = "✓"; break;
            case "health": symbol = "♥"; break;
            case "alerts": symbol = "⚠"; break;
            case "timeline": symbol = "◷"; break;
            case "management": symbol = "⚙"; break;
            case "family": symbol = "♧"; break;
            case "audit": symbol = "▤"; break;
            default: symbol = "•";
        }

        return "<a class='nav-link" + (active ? " active" : "") +
                "' href='" + safe(href) + "'>" +
                "<span class='nav-icon'>" + symbol + "</span>" +
                "<span>" + safe(label) + "</span></a>";
    }


}