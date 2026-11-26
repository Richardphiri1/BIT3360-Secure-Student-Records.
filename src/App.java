
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import org.mindrot.jbcrypt.BCrypt;

public class App {

    private static final String URL =
        "jdbc:mysql://localhost:3306/bit3360_secure_records";

    private static final String AUTH_USER = "bit_auth";
    private static final String AUTH_PASSWORD = "Auth@3360Secure!";

    private static final String ADMIN_USER = "bit_admin";
    private static final String ADMIN_PASSWORD = "Admin@3360Secure!";

    private static final String LECTURER_USER = "bit_lecturer";
    private static final String LECTURER_PASSWORD = "Lecturer@3360Secure!";

    private static final String STUDENT_USER = "bit_student";
    private static final String STUDENT_PASSWORD = "Student@3360Secure!";

    // Stores information about the logged-in user.
    static class UserSession {
        String username;
        String role;
        Integer studentId;

        UserSession(String username, String role, Integer studentId) {
            this.username = username;
            this.role = role;
            this.studentId = studentId;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(App::showLogin);
    }

    // CONNECT USING THE APPROPRIATE DATABASE ACCOUNT
    private static Connection connectAs(String role) throws SQLException {

        switch (role) {
            case "ADMIN":
                return DriverManager.getConnection(
                    URL, ADMIN_USER, ADMIN_PASSWORD);

            case "LECTURER":
                return DriverManager.getConnection(
                    URL, LECTURER_USER, LECTURER_PASSWORD);

            case "STUDENT":
                return DriverManager.getConnection(
                    URL, STUDENT_USER, STUDENT_PASSWORD);

            default:
                throw new SQLException("Unknown user role.");
        }
    }

    // LOGIN WINDOW
    private static void showLogin() {

        JFrame frame = new JFrame("Secure Student Records");
        frame.setSize(450, 350);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);
        frame.setResizable(false);

        JPanel panel = new JPanel(new GridLayout(6, 1, 8, 8));
        panel.setBorder(
            BorderFactory.createEmptyBorder(25, 45, 25, 45));

        JLabel title = new JLabel(
            "SECURE STUDENT RECORDS",
            SwingConstants.CENTER);

        title.setFont(new Font("Arial", Font.BOLD, 21));

        JTextField username = new JTextField();
        JPasswordField password = new JPasswordField();

        JButton login = new JButton("LOGIN");

        panel.add(title);
        panel.add(new JLabel("Username"));
        panel.add(username);
        panel.add(new JLabel("Password"));
        panel.add(password);
        panel.add(login);

        frame.add(panel);

        login.addActionListener(e -> {

            String name = username.getText().trim();
            String pass = new String(password.getPassword());

            if (name.isEmpty() || pass.isEmpty()) {
                JOptionPane.showMessageDialog(
                    frame, "Enter your username and password.");
                return;
            }

            UserSession session = authenticate(name, pass);

            if (session != null) {

                logAction(session, "LOGIN", "Successful login");

                frame.dispose();
                showDashboard(session);

            } else {

                JOptionPane.showMessageDialog(
                    frame,
                    "Invalid username or password.",
                    "Access Denied",
                    JOptionPane.ERROR_MESSAGE);

                password.setText("");
            }
        });

        frame.getRootPane().setDefaultButton(login);
        frame.setVisible(true);
    }

    // AUTHENTICATE THROUGH THE RESTRICTED AUTHENTICATION ACCOUNT
    private static UserSession authenticate(
        String username, String password) {

        String sql = """
            SELECT password_hash, role, active, student_id
            FROM app_users
            WHERE username = ?
            """;

        try (Connection conn = DriverManager.getConnection(
                URL, AUTH_USER, AUTH_PASSWORD);
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);

            try (ResultSet rs = stmt.executeQuery()) {

                if (rs.next()
                    && rs.getBoolean("active")
                    && BCrypt.checkpw(
                        password, rs.getString("password_hash"))) {

                    int id = rs.getInt("student_id");

                    Integer studentId =
                        rs.wasNull() ? null : id;

                    return new UserSession(
                        username,
                        rs.getString("role"),
                        studentId);
                }
            }

        } catch (Exception ex) {
            showError(ex);
        }

        return null;
    }

    // ROLE-BASED DASHBOARD
    private static void showDashboard(UserSession session) {

        JFrame frame = new JFrame(
            "Secure Student Records - " + session.role);

        frame.setSize(700, 450);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);

        JPanel main = new JPanel(new BorderLayout(15, 15));

        main.setBorder(
            BorderFactory.createEmptyBorder(25, 25, 25, 25));

        JLabel heading = new JLabel(
            "Welcome, " + session.username
            + " (" + session.role + ")",
            SwingConstants.CENTER);

        heading.setFont(new Font("Arial", Font.BOLD, 23));

        main.add(heading, BorderLayout.NORTH);

        JPanel buttons = new JPanel(
            new GridLayout(0, 1, 12, 12));

        if (session.role.equals("ADMIN")) {

            addButton(buttons, "Manage Students",
                () -> studentManagement(session, true));

            addButton(buttons, "Manage Users",
                () -> userManagement(session));

            addButton(buttons, "View Audit Logs",
                () -> viewAuditLogs(session));
        }

        if (session.role.equals("LECTURER")) {

            addButton(buttons, "View Students",
                () -> studentManagement(session, false));
        }

        if (session.role.equals("STUDENT")) {

            addButton(buttons, "View My Record",
                () -> viewMyRecord(session));
        }

        JButton logout = new JButton("LOGOUT");

        logout.addActionListener(e -> {
            logAction(session, "LOGOUT", "User logged out");
            frame.dispose();
            showLogin();
        });

        main.add(buttons, BorderLayout.CENTER);
        main.add(logout, BorderLayout.SOUTH);

        frame.add(main);
        frame.setVisible(true);
    }

    private static void addButton(
        JPanel panel, String label, Runnable action) {

        JButton button = new JButton(label);

        button.setFont(
            new Font("Arial", Font.BOLD, 16));

        button.addActionListener(e -> action.run());

        panel.add(button);
    }

    // STUDENT MANAGEMENT
    private static void studentManagement(
        UserSession session, boolean isAdmin) {

        JFrame frame = new JFrame("Student Management");
        frame.setSize(950, 500);
        frame.setLocationRelativeTo(null);

        String[] columns = {
            "ID", "Student Number", "Full Name",
            "Programme", "Email", "Year"
        };

        DefaultTableModel model = new DefaultTableModel(
            columns, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(model);

        refreshStudents(model, session.role);

        JPanel actions = new JPanel();

        if (isAdmin) {

            JButton add = new JButton("Add Student");
            JButton edit = new JButton("Edit Student");
            JButton delete = new JButton("Delete Student");

            add.addActionListener(e -> {

                if (studentForm(frame, null, session.role)) {
                    refreshStudents(model, session.role);

                    logAction(session, "ADD STUDENT",
                        "New student added");
                }
            });

            edit.addActionListener(e -> {

                int row = table.getSelectedRow();

                if (row < 0) {
                    JOptionPane.showMessageDialog(
                        frame, "Select a student first.");
                    return;
                }

                int id = Integer.parseInt(
                    model.getValueAt(row, 0).toString());

                if (studentForm(frame, id, session.role)) {
                    refreshStudents(model, session.role);

                    logAction(session, "UPDATE STUDENT",
                        "Student ID: " + id);
                }
            });

            delete.addActionListener(e -> {

                int row = table.getSelectedRow();

                if (row < 0) {
                    JOptionPane.showMessageDialog(
                        frame, "Select a student first.");
                    return;
                }

                int id = Integer.parseInt(
                    model.getValueAt(row, 0).toString());

                int choice = JOptionPane.showConfirmDialog(
                    frame,
                    "Are you sure you want to delete this student?",
                    "Confirm deletion",
                    JOptionPane.YES_NO_OPTION);

                if (choice == JOptionPane.YES_OPTION) {

                    if (deleteStudent(id, session.role)) {
                        refreshStudents(model, session.role);

                        logAction(session, "DELETE STUDENT",
                            "Student ID: " + id);
                    }
                }
            });

            actions.add(add);
            actions.add(edit);
            actions.add(delete);

        } else {

            JButton update = new JButton("Update Student Record");

            update.addActionListener(e -> {

                int row = table.getSelectedRow();

                if (row < 0) {
                    JOptionPane.showMessageDialog(
                        frame, "Select a student first.");
                    return;
                }

                int id = Integer.parseInt(
                    model.getValueAt(row, 0).toString());

                if (studentForm(frame, id, session.role)) {
                    refreshStudents(model, session.role);

                    logAction(session, "UPDATE STUDENT",
                        "Student ID: " + id);
                }
            });

            actions.add(update);
        }

        frame.add(new JScrollPane(table), BorderLayout.CENTER);
        frame.add(actions, BorderLayout.SOUTH);
        frame.setVisible(true);
    }

    private static void refreshStudents(
        DefaultTableModel model, String role) {

        model.setRowCount(0);

        String sql = """
            SELECT student_id, student_number, full_name,
                   programme, email, year_of_study
            FROM students
            ORDER BY student_id
            """;

        try (Connection conn = connectAs(role);
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                model.addRow(new Object[] {
                    rs.getInt("student_id"),
                    rs.getString("student_number"),
                    rs.getString("full_name"),
                    rs.getString("programme"),
                    rs.getString("email"),
                    rs.getInt("year_of_study")
                });
            }

        } catch (SQLException ex) {
            showError(ex);
        }
    }

    // ADD OR EDIT STUDENT
    private static boolean studentForm(
        JFrame parent, Integer id, String role) {

        JTextField number = new JTextField();
        JTextField name = new JTextField();
        JTextField programme = new JTextField();
        JTextField email = new JTextField();
        JTextField year = new JTextField();

        if (id != null) {

            String sql = "SELECT * FROM students WHERE student_id = ?";

            try (Connection conn = connectAs(role);
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setInt(1, id);

                try (ResultSet rs = stmt.executeQuery()) {

                    if (rs.next()) {
                        number.setText(rs.getString("student_number"));
                        name.setText(rs.getString("full_name"));
                        programme.setText(rs.getString("programme"));
                        email.setText(rs.getString("email"));
                        year.setText(
                            String.valueOf(rs.getInt("year_of_study")));
                    }
                }

            } catch (SQLException ex) {
                showError(ex);
                return false;
            }
        }

        JPanel form = new JPanel(new GridLayout(5, 2, 8, 8));

        form.add(new JLabel("Student Number:"));
        form.add(number);

        form.add(new JLabel("Full Name:"));
        form.add(name);

        form.add(new JLabel("Programme:"));
        form.add(programme);

        form.add(new JLabel("Email:"));
        form.add(email);

        form.add(new JLabel("Year of Study:"));
        form.add(year);

        int choice = JOptionPane.showConfirmDialog(
            parent, form,
            id == null ? "Add Student" : "Edit Student",
            JOptionPane.OK_CANCEL_OPTION);

        if (choice != JOptionPane.OK_OPTION) return false;

        try {

            int studyYear = Integer.parseInt(year.getText().trim());

            if (number.getText().isBlank()
                || name.getText().isBlank()
                || programme.getText().isBlank()
                || email.getText().isBlank()
                || studyYear < 1 || studyYear > 10) {

                JOptionPane.showMessageDialog(
                    parent, "Enter valid information in all fields.");

                return false;
            }

            String sql;

            if (id == null) {
                sql = """
                    INSERT INTO students
                    (student_number, full_name, programme,
                     email, year_of_study)
                    VALUES (?, ?, ?, ?, ?)
                    """;
            } else {
                sql = """
                    UPDATE students
                    SET student_number=?, full_name=?,
                        programme=?, email=?, year_of_study=?
                    WHERE student_id=?
                    """;
            }

            try (Connection conn = connectAs(role);
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setString(1, number.getText().trim());
                stmt.setString(2, name.getText().trim());
                stmt.setString(3, programme.getText().trim());
                stmt.setString(4, email.getText().trim());
                stmt.setInt(5, studyYear);

                if (id != null) {
                    stmt.setInt(6, id);
                }

                stmt.executeUpdate();

                JOptionPane.showMessageDialog(
                    parent, "Student record saved successfully.");

                return true;
            }

        } catch (Exception ex) {
            showError(ex);
        }

        return false;
    }

    private static boolean deleteStudent(int id, String role) {

        String sql = "DELETE FROM students WHERE student_id = ?";

        try (Connection conn = connectAs(role);
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            stmt.executeUpdate();

            return true;

        } catch (SQLException ex) {
            showError(ex);
            return false;
        }
    }

    // STUDENT CAN VIEW ONLY THEIR LINKED RECORD IN THE APPLICATION
    private static void viewMyRecord(UserSession session) {

        if (session.studentId == null) {
            JOptionPane.showMessageDialog(
                null, "No student record is linked to this account.");
            return;
        }

        String sql = """
            SELECT student_number, full_name, programme,
                   email, year_of_study
            FROM students
            WHERE student_id = ?
            """;

        try (Connection conn = connectAs(session.role);
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, session.studentId);

            try (ResultSet rs = stmt.executeQuery()) {

                if (rs.next()) {

                    String details =
                        "Student Number: " + rs.getString("student_number")
                        + "\nFull Name: " + rs.getString("full_name")
                        + "\nProgramme: " + rs.getString("programme")
                        + "\nEmail: " + rs.getString("email")
                        + "\nYear: " + rs.getInt("year_of_study");

                    JOptionPane.showMessageDialog(
                        null, details,
                        "My Student Record",
                        JOptionPane.INFORMATION_MESSAGE);

                } else {
                    JOptionPane.showMessageDialog(
                        null, "Student record not found.");
                }
            }

        } catch (SQLException ex) {
            showError(ex);
        }
    }

    // USER MANAGEMENT - ADMIN ONLY
    private static void userManagement(UserSession session) {

        JFrame frame = new JFrame("User Management");
        frame.setSize(900, 480);
        frame.setLocationRelativeTo(null);
        frame.setLayout(new BorderLayout(10, 10));

        String[] columns = {
            "User ID", "Username", "Role", "Active", "Student ID"
        };

        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);

        refreshUsers(model);

        JButton add = new JButton("Create User");
        JButton edit = new JButton("Edit User");
        JButton delete = new JButton("Delete User");
        JButton toggle = new JButton("Deactivate / Reactivate");

        add.addActionListener(e -> {
            if (userForm(frame, null, session)) {
                refreshUsers(model);
            }
        });

        edit.addActionListener(e -> {
            int row = selectedUserRow(table, model, frame);
            if (row < 0) return;

            int userId = Integer.parseInt(model.getValueAt(row, 0).toString());
            String targetUsername = model.getValueAt(row, 1).toString();

            // Changing the currently logged-in account could invalidate
            // the active session, so manage another account instead.
            if (targetUsername.equals(session.username)) {
                JOptionPane.showMessageDialog(
                    frame,
                    "You cannot edit the account you are currently using. "
                    + "Log in with another administrator account to edit it.",
                    "Current account",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (userForm(frame, userId, session)) {
                refreshUsers(model);
            }
        });

        delete.addActionListener(e -> {
            int row = selectedUserRow(table, model, frame);
            if (row < 0) return;

            int userId = Integer.parseInt(model.getValueAt(row, 0).toString());
            String targetUsername = model.getValueAt(row, 1).toString();
            String targetRole = model.getValueAt(row, 2).toString();

            if (targetUsername.equals(session.username)) {
                JOptionPane.showMessageDialog(
                    frame,
                    "You cannot delete the account you are currently using.",
                    "Deletion blocked",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }

            int choice = JOptionPane.showConfirmDialog(
                frame,
                "Permanently delete the login account '" + targetUsername
                    + "' (" + targetRole + ")?\n\n"
                    + "The student's academic record, if any, will NOT be deleted.\n"
                    + "This action cannot be undone.",
                "Confirm user deletion",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

            if (choice == JOptionPane.YES_OPTION) {
                if (deleteUser(userId, targetUsername, session)) {
                    refreshUsers(model);
                    JOptionPane.showMessageDialog(
                        frame, "User account deleted successfully.");
                }
            }
        });

        toggle.addActionListener(e -> {
            int row = selectedUserRow(table, model, frame);
            if (row < 0) return;

            int userId = Integer.parseInt(model.getValueAt(row, 0).toString());
            String targetUsername = model.getValueAt(row, 1).toString();
            boolean currentlyActive =
                Boolean.parseBoolean(model.getValueAt(row, 3).toString());

            if (targetUsername.equals(session.username)) {
                JOptionPane.showMessageDialog(
                    frame,
                    "You cannot deactivate the account you are currently using.",
                    "Current account",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }

            boolean newStatus = !currentlyActive;
            String actionWord = newStatus ? "reactivate" : "deactivate";

            int choice = JOptionPane.showConfirmDialog(
                frame,
                "Are you sure you want to " + actionWord + " '"
                    + targetUsername + "'?",
                "Confirm account status change",
                JOptionPane.YES_NO_OPTION);

            if (choice == JOptionPane.YES_OPTION) {
                if (setUserActive(userId, targetUsername, newStatus, session)) {
                    refreshUsers(model);
                    JOptionPane.showMessageDialog(
                        frame,
                        "Account " + (newStatus ? "reactivated" : "deactivated")
                            + " successfully.");
                }
            }
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 8));
        actions.add(add);
        actions.add(edit);
        actions.add(delete);
        actions.add(toggle);

        frame.add(new JScrollPane(table), BorderLayout.CENTER);
        frame.add(actions, BorderLayout.SOUTH);
        frame.setVisible(true);
    }

    private static int selectedUserRow(
        JTable table, DefaultTableModel model, JFrame parent) {

        int viewRow = table.getSelectedRow();

        if (viewRow < 0) {
            JOptionPane.showMessageDialog(parent, "Select a user first.");
            return -1;
        }

        return table.convertRowIndexToModel(viewRow);
    }

    // CREATE OR EDIT A USER ACCOUNT
    private static boolean userForm(
        JFrame parent, Integer userId, UserSession session) {

        JTextField username = new JTextField();
        JPasswordField password = new JPasswordField();
        JComboBox<String> role = new JComboBox<>(
            new String[]{"ADMIN", "LECTURER", "STUDENT"});
        JTextField studentId = new JTextField();
        JCheckBox active = new JCheckBox("Account is active", true);

        boolean editing = userId != null;

        if (editing) {
            String sql = """
                SELECT username, role, student_id, active
                FROM app_users
                WHERE user_id = ?
                """;

            try (Connection conn = connectAs("ADMIN");
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setInt(1, userId);

                try (ResultSet rs = stmt.executeQuery()) {
                    if (!rs.next()) {
                        JOptionPane.showMessageDialog(
                            parent, "The selected user no longer exists.");
                        return false;
                    }

                    username.setText(rs.getString("username"));
                    role.setSelectedItem(rs.getString("role"));

                    Object linkedStudent = rs.getObject("student_id");
                    studentId.setText(
                        linkedStudent == null ? "" : linkedStudent.toString());

                    active.setSelected(rs.getBoolean("active"));
                }

            } catch (SQLException ex) {
                showError(ex);
                return false;
            }
        }

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Username:"));
        form.add(username);
        form.add(new JLabel(editing
            ? "New Password (leave blank to keep current):"
            : "Password:"));
        form.add(password);
        form.add(new JLabel("Role:"));
        form.add(role);
        form.add(new JLabel("Student ID (required for STUDENT):"));
        form.add(studentId);

        if (editing) {
            form.add(new JLabel("Account status:"));
            form.add(active);
        }

        int choice = JOptionPane.showConfirmDialog(
            parent,
            form,
            editing ? "Edit User" : "Create User",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE);

        if (choice != JOptionPane.OK_OPTION) return false;

        String newUsername = username.getText().trim();
        String rawPassword = new String(password.getPassword());
        String selectedRole = role.getSelectedItem().toString();
        String linkedIdText = studentId.getText().trim();

        if (newUsername.isBlank()) {
            JOptionPane.showMessageDialog(parent, "Username is required.");
            return false;
        }

        if (!editing && rawPassword.isBlank()) {
            JOptionPane.showMessageDialog(parent, "Password is required.");
            return false;
        }

        Integer linkedStudentId = null;

        if (selectedRole.equals("STUDENT")) {
            try {
                linkedStudentId = Integer.parseInt(linkedIdText);
                if (linkedStudentId <= 0) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(
                    parent, "Enter a valid Student ID for a student account.");
                return false;
            }
        }

        String sql;

        if (editing) {
            if (rawPassword.isBlank()) {
                sql = """
                    UPDATE app_users
                    SET username = ?, role = ?, student_id = ?, active = ?
                    WHERE user_id = ?
                    """;
            } else {
                sql = """
                    UPDATE app_users
                    SET username = ?, password_hash = ?, role = ?,
                        student_id = ?, active = ?
                    WHERE user_id = ?
                    """;
            }
        } else {
            sql = """
                INSERT INTO app_users
                    (username, password_hash, role, student_id, active)
                VALUES (?, ?, ?, ?, TRUE)
                """;
        }

        try (Connection conn = connectAs("ADMIN");
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (editing && rawPassword.isBlank()) {
                stmt.setString(1, newUsername);
                stmt.setString(2, selectedRole);

                if (linkedStudentId == null) {
                    stmt.setNull(3, Types.INTEGER);
                } else {
                    stmt.setInt(3, linkedStudentId);
                }

                stmt.setBoolean(4, active.isSelected());
                stmt.setInt(5, userId);

            } else if (editing) {
                stmt.setString(1, newUsername);
                stmt.setString(2,
                    BCrypt.hashpw(rawPassword, BCrypt.gensalt(12)));
                stmt.setString(3, selectedRole);

                if (linkedStudentId == null) {
                    stmt.setNull(4, Types.INTEGER);
                } else {
                    stmt.setInt(4, linkedStudentId);
                }

                stmt.setBoolean(5, active.isSelected());
                stmt.setInt(6, userId);

            } else {
                stmt.setString(1, newUsername);
                stmt.setString(2,
                    BCrypt.hashpw(rawPassword, BCrypt.gensalt(12)));
                stmt.setString(3, selectedRole);

                if (linkedStudentId == null) {
                    stmt.setNull(4, Types.INTEGER);
                } else {
                    stmt.setInt(4, linkedStudentId);
                }
            }

            stmt.executeUpdate();

            String action = editing ? "UPDATE USER" : "CREATE USER";
            logAction(session, action,
                "Account: " + newUsername + "; role: " + selectedRole);

            JOptionPane.showMessageDialog(
                parent,
                editing ? "User account updated successfully."
                        : "User account created successfully.");

            return true;

        } catch (Exception ex) {
            showError(ex);
            return false;
        }
    }

    private static boolean deleteUser(
        int userId, String targetUsername, UserSession session) {

        String sql = "DELETE FROM app_users WHERE user_id = ?";

        try (Connection conn = connectAs("ADMIN");
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            int deleted = stmt.executeUpdate();

            if (deleted == 0) {
                JOptionPane.showMessageDialog(
                    null, "The selected user was not found.");
                return false;
            }

            logAction(session, "DELETE USER",
                "Deleted account: " + targetUsername);

            return true;

        } catch (SQLException ex) {
            showError(ex);
            return false;
        }
    }

    private static boolean setUserActive(
        int userId, String targetUsername, boolean active,
        UserSession session) {

        String sql = "UPDATE app_users SET active = ? WHERE user_id = ?";

        try (Connection conn = connectAs("ADMIN");
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setBoolean(1, active);
            stmt.setInt(2, userId);
            int updated = stmt.executeUpdate();

            if (updated == 0) {
                JOptionPane.showMessageDialog(
                    null, "The selected user was not found.");
                return false;
            }

            logAction(session,
                active ? "REACTIVATE USER" : "DEACTIVATE USER",
                "Account: " + targetUsername);

            return true;

        } catch (SQLException ex) {
            showError(ex);
            return false;
        }
    }

    private static void refreshUsers(DefaultTableModel model) {

        model.setRowCount(0);

        String sql = """
            SELECT user_id, username, role, active, student_id
            FROM app_users
            ORDER BY user_id
            """;

        try (Connection conn = connectAs("ADMIN");
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                model.addRow(new Object[] {
                    rs.getInt("user_id"),
                    rs.getString("username"),
                    rs.getString("role"),
                    rs.getBoolean("active"),
                    rs.getObject("student_id")
                });
            }

        } catch (SQLException ex) {
            showError(ex);
        }
    }

    // AUDIT LOGGING
    private static void logAction(
        UserSession session, String action, String details) {

        String sql = """
            INSERT INTO audit_logs (username, action, details)
            VALUES (?, ?, ?)
            """;

        try (Connection conn = connectAs(session.role);
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, session.username);
            stmt.setString(2, action);
            stmt.setString(3, details);

            stmt.executeUpdate();

        } catch (SQLException ex) {
            System.err.println(
                "Audit logging failed: " + ex.getMessage());
        }
    }

    // VIEW AUDIT LOGS - ADMIN ONLY
    private static void viewAuditLogs(UserSession session) {

        JFrame frame = new JFrame("System Audit Logs");
        frame.setSize(850, 450);
        frame.setLocationRelativeTo(null);

        String[] columns = {
            "Log ID", "Username", "Action", "Details", "Event Time"
        };

        DefaultTableModel model = new DefaultTableModel(
            columns, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        String sql = """
            SELECT * FROM audit_logs
            ORDER BY event_time DESC
            """;

        try (Connection conn = connectAs("ADMIN");
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                model.addRow(new Object[] {
                    rs.getLong("log_id"),
                    rs.getString("username"),
                    rs.getString("action"),
                    rs.getString("details"),
                    rs.getTimestamp("event_time")
                });
            }

        } catch (SQLException ex) {
            showError(ex);
        }

        frame.add(new JScrollPane(new JTable(model)));
        frame.setVisible(true);
    }

    private static void showError(Exception ex) {

        JOptionPane.showMessageDialog(
            null,
            ex.getMessage(),
            "System Error",
            JOptionPane.ERROR_MESSAGE);
    }
}
