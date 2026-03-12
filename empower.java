import java.util.*;
public class empower {
    public static void main(String[] args) {
        new MainApplication().start();
    }
}

class MainApplication {
    
    User[] users = new User[20];
    int userCount = 0;

    Session[] sessionCatalog = new Session[30];//for sessions created by users and auto-generated sessions
    int sessionCount = 0;

    CreditManager creditManager = new CreditManager();//credit manager to handle earning and spending credits

    Scanner s = new Scanner(System.in);

    int nextSessionId = 1;
    int nextBookingId = 1;

    String[] Options = {"Sign Up", "Login", "Exit"};


    // DSA implementations: stack for tracking last actions, queue for booking processing, linked list for logging teach skills
    // Hashing purpose (easy words):
    // We save email -> user position so when someone logs in we can find the user quickly,
    // instead of scanning all users every time. This makes login faster when users grow.
    SimpleStack actionStack = new SimpleStack();
    SimpleQueue bookingQueue = new SimpleQueue();
    SimpleLinkedList teachSkillLog = new SimpleLinkedList();
    SimpleHashTable emailIndex = new SimpleHashTable();

    MainApplication() {
        seedSessions();
    }

    public void start() {
        // STEP 1 - Landing Page (index.html)
        while (true) {
            System.out.println("\nWelcome to Empower Growth With Passing Time");
            for (int i = 0; i < Options.length; i++) {
                System.out.println((i + 1) + ". " + Options[i]);
            }

            int choice = readChoice("Choose option: ", 1, 3);
            if (choice == 1) {
                signup();
            } else if (choice == 2) {
                login();
            } else {
                System.out.println("Exiting application. Thank you for your time.");
                return;
            }
        }
    }

    // STEP 2 - Signup Page (signup.html)
    void signup() {
        System.out.println("\n--- Sign Up ---");

        String name = getName();
        String email = getEmail();
        String password = getPassword();

        if (findUserByEmail(email) != null) {
            System.out.println("Account already exists with this email. Please login.");
            return;
        }

        SkillArray learnSkills = getSkillList("What skills do you want to learn? (comma separated): ");
        SkillArray teachSkills = getSkillList("What skills can you teach? (comma separated): ");

        User user = new User(name, email, password, learnSkills.items, learnSkills.count, teachSkills.items, teachSkills.count);
        addUser(user);

        // linked list usage: track initial teach skills (internal only)
        for (int i = 0; i < teachSkills.count; i++) {
            teachSkillLog.add(teachSkills.items[i].getName());
        }

        System.out.println("Signup successful. Redirecting to Home Page...");
        home(user);
    }

    // STEP 3 - Login Process
    void login() {
        System.out.println("\n--- Login ---");
        String email = readNonEmpty("Email: ");
        String password = readNonEmpty("Password: ");

        User user = findUserByEmail(email);
        if (user == null || !user.getPassword().equals(password)) {
            System.out.println("Invalid credentials. Please try again.");
            return;
        }

        System.out.println("Login successful. You have " + user.getTotalCredits() + " credits available.");
        home(user);
    }

    // STEP 4 - Home Page (home.html)
    void home(User user) {
        while (true) {
            System.out.println("\n=== Home Page ===");
            System.out.println("Logged in as: " + user.getName());
            System.out.println("1. Home page");
            System.out.println("2. Dashboard");
            System.out.println("3. Profile View");
            System.out.println("4. Logout");

            int choice = readChoice("Choose option: ", 1, 4);
            if (choice == 1) {
                skills(user);
            } else if (choice == 2) {
                dashboard(user);
            } else if (choice == 3) {
                profile(user);
            } else {
                System.out.println("Logged out. Returning to Landing Page...");
                return;
            }
        }
    }

    // STEP 5 - Skills Page (skills.html)
    void skills(User user) {
        while (true) {
            System.out.println("\n=== Skills Page ===");
            System.out.println("If you learn 1 hr, you will lose 1 credit.");
            System.out.println("1. Browse Available Sessions");
            System.out.println("2. Book a Session to Learn");
            System.out.println("3. My Bookings");
            System.out.println("4. Back to Home");

            int choice = readChoice("Choose option: ", 1, 4);
            if (choice == 1) {
                SessionArray learnableSessions = getLearnSessions(user);
                if (learnableSessions.count == 0) {
                    System.out.println("No sessions available for your learning skills.");
                } else {
                    showSessions(learnableSessions.items, learnableSessions.count);
                }
            } else if (choice == 2) {
                bookSession(user);
            } else if (choice == 3) {
                showBookings(user.getBookedSessions(), user.getBookedSessionsCount());
            } else {
                return;
            }
        }
    }

    // STEP 6 - Credits System
    void bookSession(User user) {
        SessionArray learnableSessions = getLearnSessions(user);
        if (learnableSessions.count == 0) {
            System.out.println("No sessions available to book for your learning skills.");
            return;
        }

        showSessions(learnableSessions.items, learnableSessions.count);
        int id = readChoice("Enter Session ID to book: ", 1, Integer.MAX_VALUE);
        Session session = findSessionById(learnableSessions.items, learnableSessions.count, id);
        if (session == null) {
            System.out.println("Session not found in your learning list.");
            return;
        }

        // queue usage: enqueue and immediately process booking
        bookingQueue.enqueue(session);
        Session queuedSession = bookingQueue.dequeue();
        if (queuedSession == null) {
            queuedSession = session;
        }

        boolean spent = creditManager.spendCredits(user, 1);
        if (!spent) {
            System.out.println("Booking failed: Not enough credits.");
            return;
        }

        Booking booking = new Booking(nextBookingId++, queuedSession, nowMs());
        user.addBooking(booking);
        System.out.println("Session booked successfully. 1 credit spent.");
        System.out.println("Session date: " + fmtDate(queuedSession.getScheduledAt()) + " | Time: " + fmtTime(queuedSession.getScheduledAt()));
    }

    void createSession(User user) {
        String skillName = readNonEmpty("Enter skill name you want to teach: ");
        if (!teachSkillExists(user, skillName)) {
            System.out.println(
                "When you created your account you saved skill as " + joinSkills(user.getSkillsToTeach(), user.getSkillsToTeachCount()) +
                " but entered " + skillName + ", please check your profile and update it"
            );
            return;
        }
        String topic = readNonEmpty("Enter topic name: ");
        long scheduledAt = getSessionDateTime();

        Session offered = new Session(
            nextSessionId++,
            skillName,
            topic,
            user.getName(),
            5.0,
            scheduledAt
        );
        addSessionToCatalog(offered);
        user.addOfferedTeachSession(offered);

        // stack usage: track last action (internal only)
        actionStack.push("CREATED_SESSION:" + skillName);
        teachSkillLog.add(skillName);

        System.out.println("Successfully created session.");
        System.out.println("Session date: " + fmtDate(scheduledAt) + " | Time: " + fmtTime(scheduledAt));
    }

    // STEP 7 - Dashboard Page (dashboard.html)
    void dashboard(User user) {
        while (true) {
            System.out.println("\n=== Dashboard ===");
            System.out.println("If you teach 1 hr, you will get 1 credit.");
            System.out.println("1. Create Session (Skill + Date/Time)");
            System.out.println("2. Back");

            int choice = readChoice("Choose option: ", 1, 2);
            if (choice == 1) {
                createSession(user);
            } else {
                return;
            }
        }
    }

    // STEP 8 - Profile View
    void profile(User user) {
        while (true) {
            System.out.println("\n=== Profile View ===");
            System.out.println("1. Display Details");
            System.out.println("2. Update Skills to Learn");
            System.out.println("3. Update Skills to Teach");
            System.out.println("4. Back");

            int choice = readChoice("Choose option: ", 1, 4);
            if (choice == 1) {
                showProfile(user);
            } else if (choice == 2) {
                editLearnSkills(user);
            } else if (choice == 3) {
                editTeachSkills(user);
            } else {
                return;
            }
        }
    }

    void showProfile(User user) {
        System.out.println("\n--- Profile Details ---");
        System.out.println("Name                : " + user.getName());
        System.out.println("Skills to learn     : " + joinSkills(user.getSkillsToLearn(), user.getSkillsToLearnCount()));
        System.out.println("Skills to teach     : " + joinSkills(user.getSkillsToTeach(), user.getSkillsToTeachCount()));
        System.out.println("Created sessions    : " + joinSessions(user.getOfferedTeachSessions(), user.getOfferedTeachSessionsCount()));
        System.out.println("Credits earned      : " + user.getCreditsEarned());
        System.out.println("Credits lost (spent): " + user.getCreditsSpent());
        System.out.println("Total credits       : " + user.getTotalCredits());
    }

    void editLearnSkills(User user) {
        SkillArray updated = editSkills(
            user.getSkillsToLearn(),
            user.getSkillsToLearnCount(),
            "learn"
        );
        user.setSkillsToLearn(updated.items, updated.count);
    }

    void editTeachSkills(User user) {
        SkillArray updated = editSkills(
            user.getSkillsToTeach(),
            user.getSkillsToTeachCount(),
            "teach"
        );
        user.setSkillsToTeach(updated.items, updated.count);
    }

    SkillArray editSkills(Skill[] currentSkills, int currentCount, String label) {
        Skill[] skills = new Skill[Math.max(10, currentCount + 5)];
        int count = 0;
        for (int i = 0; i < currentCount; i++) {
            skills[count++] = currentSkills[i];
        }

        boolean remove = readYesNo("Do you want to remove any skill? (yes/no): ");
        if (remove) {
            while (true) {
                String removeName = readNonEmpty("Which skill do you want to remove: ");
                int idx = findSkillPos(skills, count, removeName);
                if (idx >= 0) {
                    for (int i = idx; i < count - 1; i++) {
                        skills[i] = skills[i + 1];
                    }
                    skills[count - 1] = null;
                    count--;
                    System.out.println("Removed successfully: " + removeName);
                } else {
                    System.out.println("Skill not found: " + removeName);
                }
                boolean removeMore = readYesNo("Do you want to remove another skill? (yes/no): ");
                if (!removeMore) break;
            }
        }

        boolean add = readYesNo("Do you want to add another skill? (yes/no): ");
        if (add) {
            while (true) {
                String addName = readNonEmpty("Which skill do you want to add: ");
                if (findSkillPos(skills, count, addName) >= 0) {
                    System.out.println("Skill already exists: " + addName);
                } else {
                    if (count >= skills.length) {
                        Skill[] expanded = new Skill[skills.length * 2];
                        for (int i = 0; i < skills.length; i++) expanded[i] = skills[i];
                        skills = expanded;
                    }
                    skills[count++] = new Skill(addName, "Pending");
                    System.out.println("Added successfully: " + addName);
                }
                boolean addMore = readYesNo("Do you want to add another skill? (yes/no): ");
                if (!addMore) break;
            }
        }

        System.out.println("Skills to " + label + " updated successfully.");
        return new SkillArray(skills, count);
    }

    int findSkillPos(Skill[] skills, int count, String name) {
        String target = normSkill(name);
        for (int i = 0; i < count; i++) {
            if (normSkill(skills[i].getName()).equals(target)) return i;
        }
        return -1;
    }

    // Utilities - users
    void addUser(User user) {
        if (userCount >= users.length) {
            User[] expanded = new User[users.length * 2];
            for (int i = 0; i < users.length; i++) expanded[i] = users[i];
            users = expanded;
        }
        users[userCount++] = user;
        // Hashing purpose: store this user's email in the hash table
        // so later login can jump directly to the user without checking all users.
        emailIndex.put(user.getEmail(), userCount - 1);
    }

    User findUserByEmail(String email) {
        String norm = normalize(email);
        // Hashing purpose: try fast lookup by email.
        // If hash lookup fails, we still do normal search to keep behavior correct.
        int idx = emailIndex.get(email);
        if (idx >= 0 && idx < userCount) {
            if (normalize(users[idx].getEmail()).equals(norm)) return users[idx];
        }
        for (int i = 0; i < userCount; i++) {
            if (normalize(users[i].getEmail()).equals(norm)) return users[i];
        }
        return null;
    }

    // Utilities - sessions
    void addSessionToCatalog(Session session) {
        if (sessionCount >= sessionCatalog.length) {
            Session[] expanded = new Session[sessionCatalog.length * 2];
            for (int i = 0; i < sessionCatalog.length; i++) expanded[i] = sessionCatalog[i];
            sessionCatalog = expanded;
        }
        sessionCatalog[sessionCount++] = session;
    }

    Session findSessionById(Session[] sessions, int count, int id) {
        for (int i = 0; i < count; i++) {
            if (sessions[i].getId() == id) return sessions[i];
        }
        return null;
    }

    SessionArray getLearnSessions(User user) {
        ensureLearnSessions(user);
        Session[] learnable = new Session[sessionCount];
        int count = 0;
        for (int i = 0; i < sessionCount; i++) {
            Session session = sessionCatalog[i];
            for (int j = 0; j < user.getSkillsToLearnCount(); j++) {
                if (skillMatch(user.getSkillsToLearn()[j].getName(), session.getSkillName())) {
                    learnable[count++] = session;
                    break;
                }
            }
        }
        sortSessions(learnable, count);
        return new SessionArray(learnable, count);
    }

    void ensureLearnSessions(User user) {
        for (int i = 0; i < user.getSkillsToLearnCount(); i++) {
            String skillName = user.getSkillsToLearn()[i].getName().trim();
            boolean hasSession = false;
            for (int j = 0; j < sessionCount; j++) {
                if (skillMatch(skillName, sessionCatalog[j].getSkillName())) {
                    hasSession = true;
                    break;
                }
            }
            if (!hasSession) autoSessions(skillName);
        }
    }

    void autoSessions(String skillName) {
        long base = futureBase();
        addSessionToCatalog(new Session(
            nextSessionId++,
            skillName,
            skillName + " Fundamentals",
            "Aarav",
            4.8,
            addHours(base, 1)
        ));
        addSessionToCatalog(new Session(
            nextSessionId++,
            skillName,
            skillName + " Practice Session",
            "Meera",
            4.6,
            addHours(base, 3)
        ));
    }

    // Selection sort: orders sessions by rating (desc) then time (asc)
    void sortSessions(Session[] sessions, int count) {
        for (int i = 0; i < count - 1; i++) {
            int best = i;
            for (int j = i + 1; j < count; j++) {
                if (cmpSessions(sessions[best], sessions[j]) > 0) {
                    best = j;
                }
            }
            if (best != i) {
                Session tmp = sessions[i];
                sessions[i] = sessions[best];
                sessions[best] = tmp;
            }
        }
    }

    int cmpSessions(Session a, Session b) {
        if (a.getRating() < b.getRating()) return 1;
        if (a.getRating() > b.getRating()) return -1;
        long at = a.getScheduledAt();
        long bt = b.getScheduledAt();
        if (at > bt) return 1;
        if (at < bt) return -1;
        return 0;
    }

    boolean skillMatch(String learnSkillName, String sessionSkillName) {
        String learn = normSkill(learnSkillName);
        String sessionSkill = normSkill(sessionSkillName);
        return sessionSkill.equals(learn);
    }

    boolean teachSkillExists(User user, String enteredSkill) {
        String entered = normSkill(enteredSkill);
        for (int i = 0; i < user.getSkillsToTeachCount(); i++) {
            if (normSkill(user.getSkillsToTeach()[i].getName()).equals(entered)) return true;
        }
        return false;
    }

    void showSessions(Session[] sessions, int count) {
        System.out.println("\n--- Session Catalog ---");
        for (int i = 0; i < count; i++) {
            Session s = sessions[i];
            System.out.println(
                "ID: " + s.getId() +
                " | Skill: " + s.getSkillName() +
                " | Topic: " + s.getTopic() +
                " | Mentor: " + s.getMentorName() +
                " | Rating: " + s.getRating() +
                " | Date: " + fmtDate(s.getScheduledAt()) +
                " | Time: " + fmtTime(s.getScheduledAt())
            );
        }
    }

    void showBookings(Booking[] bookings, int count) {
        System.out.println("Booked sessions detail:");
        if (count == 0) {
            System.out.println("- None");
            return;
        }
        for (int i = 0; i < count; i++) {
            Session session = bookings[i].getSession();
            System.out.println(
                "- " + session.getTopic() +
                " | Session date: " + fmtDate(session.getScheduledAt()) +
                " | Session time: " + fmtTime(session.getScheduledAt())
            );
        }
    }

    String getName() {
        while (true) {
            String name = readNonEmpty("Name: ");
            try {
                validateName(name);
                return name;
            } catch (ValidationException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    String getEmail() {
        while (true) {
            String email = readNonEmpty("Email: ");
            try {
                validateEmail(email);
                return email;
            } catch (ValidationException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    void validateEmail(String email) throws ValidationException {
        if (email == null) throw new ValidationException("Invalid email format.");
        String trimmed = email.trim();
        if (trimmed.length() < 5) throw new ValidationException("Invalid email format.");
        if (trimmed.indexOf(' ') >= 0) throw new ValidationException("Invalid email format.");
        int atPos = trimmed.indexOf('@');
        if (atPos <= 0) throw new ValidationException("Invalid email format.");
        if (atPos != trimmed.lastIndexOf('@')) throw new ValidationException("Invalid email format.");
        String domain = trimmed.substring(atPos + 1);
        if (domain.length() < 3) throw new ValidationException("Invalid email format.");
        int dotPos = domain.indexOf('.');
        if (dotPos <= 0 || dotPos == domain.length() - 1) throw new ValidationException("Invalid email format.");
    }

    String getPassword() {
        while (true) {
            String password = readNonEmpty("Password: ");
            try {
                validatePassword(password);
                return password;
            } catch (ValidationException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    void validateName(String name) throws ValidationException {
        int letterCount = 0;
        boolean valid = true;
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (Character.isLetter(c)) {
                letterCount++;
            } else if (c == ' ') {
                // allow spaces
            } else {
                valid = false;
                break;
            }
        }
        if (!(valid && letterCount >= 5)) {
            throw new ValidationException("Invalid name. At least 5 alphabets should be there.");
        }
    }

    void validatePassword(String password) throws ValidationException {
        if (password.length() < 5) {
            throw new ValidationException("Password must be at least 5 characters.");
        }
    }

    SkillArray getSkillList(String prompt) {
        while (true) {
            String input = readNonEmpty(prompt);
            SkillArray skills = parseSkillList(input);
            if (skills.count > 0) return skills;
            System.out.println("Please enter at least one valid skill.");
        }
    }

    SkillArray parseSkillList(String csv) {
        StringArray parts = splitComma(csv);
        Skill[] skills = new Skill[parts.count];
        int count = 0;
        for (int i = 0; i < parts.count; i++) {
            String token = parts.items[i].trim();
            if (token.length() == 0) continue;
            if (hasSkill(skills, count, token)) continue;
            skills[count++] = new Skill(token, "Pending");
        }
        return new SkillArray(skills, count);
    }

    boolean hasSkill(Skill[] skills, int count, String name) {
        String norm = normalize(name);
        for (int i = 0; i < count; i++) {
            if (normalize(skills[i].getName()).equals(norm)) return true;
        }
        return false;
    }

    StringArray splitComma(String input) {
        StringArray arr = new StringArray();
        arr.items = new String[8];
        arr.count = 0;

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == ',') {
                addToken(arr, sb);
            } else {
                sb.append(c);
            }
        }
        addToken(arr, sb);
        return arr;
    }

    void addToken(StringArray arr, StringBuilder sb) {
        String token = sb.toString().trim();
        sb.setLength(0);
        if (token.length() == 0) return;
        if (arr.count >= arr.items.length) {
            String[] expanded = new String[arr.items.length * 2];
            for (int i = 0; i < arr.items.length; i++) expanded[i] = arr.items[i];
            arr.items = expanded;
        }
        arr.items[arr.count++] = token;
    }

    long getSessionDateTime() {
        while (true) {
            String dateInput = readNonEmpty("Enter session date (dd-MM-yyyy): ");
            int[] dateParts; long inputDateStart;
            try { dateParts = parseDateInput(dateInput); inputDateStart = buildMs(dateParts[0], dateParts[1], dateParts[2], 0, 0); }
            catch (Exception e) { System.out.println("Invalid date format. Use dd-MM-yyyy."); continue; }
            if (inputDateStart < todayStart()) {
                System.out.println("Invalid date, enter present or future date.");
                continue;
            }

            String timeInput = readNonEmpty("Enter session time (HH:mm): ");
            int[] timeParts; long inputDateTime;
            try { timeParts = parseTimeInput(timeInput); inputDateTime = buildMs(dateParts[0], dateParts[1], dateParts[2], timeParts[0], timeParts[1]); }
            catch (Exception e) { System.out.println("Invalid time, enter correct time in HH:mm format."); continue; }
            if (inputDateTime < floorMin(nowMs())) {
                System.out.println("Invalid date/time, enter current or future time.");
                continue;
            }
            return inputDateTime;
        }
    }

    int readChoice(String message, int min, int max) {
        while (true) {
            try {
                System.out.print(message);
                String raw = s.nextLine().trim();
                int value = Integer.parseInt(raw);
                if (value < min || value > max) {
                    if (max == Integer.MAX_VALUE) {
                        System.out.println("Please enter a value >= " + min);
                    } else {
                        System.out.println("Please enter a value between " + min + " and " + max);
                    }
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Enter numeric value only.");
            } catch (Exception e) {
                System.out.println("Unexpected input error. Try again.");
            }
        }
    }

    String readNonEmpty(String message) {
        while (true) {
            System.out.print(message);
            String value = s.nextLine().trim();
            if (value.length() > 0) return value;
            System.out.println("Input cannot be empty.");
        }
    }

    boolean readYesNo(String message) {
        while (true) {
            String value = readNonEmpty(message);
            String norm = normalize(value);
            if (norm.equals("yes") || norm.equals("y")) return true;
            if (norm.equals("no") || norm.equals("n")) return false;
            System.out.println("Please enter yes or no.");
        }
    }

    String normalize(String text) {
        return text == null ? "" : text.trim().toLowerCase();
    }

    // Normalize skill names : lower-case, trim, collapse spaces, treat '&' as 'and'
    String normSkill(String text) {
        if (text == null) return "";
        String lower = text.trim().toLowerCase();
        StringBuilder sb = new StringBuilder();
        boolean lastSpace = false;
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if (c == '&') {
                if (sb.length() > 0 && !lastSpace) {
                    sb.append(' ');
                }
                sb.append("and");
                sb.append(' ');
                lastSpace = true;
            } else if (Character.isWhitespace(c)) {
                if (!lastSpace) {
                    sb.append(' ');
                    lastSpace = true;
                }
            } else {
                sb.append(c);
                lastSpace = false;
            }
        }
        String result = sb.toString().trim();
        return result;
    }

    String joinSkills(Skill[] skills, int count) {
        if (count == 0) return "None";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) sb.append(", ");
            sb.append(skills[i].getName());
        }
        return sb.toString();
    }

    String joinSessions(Session[] sessions, int count) {
        if (count == 0) return "None";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) sb.append(", ");
            sb.append(
                sessions[i].getTopic() + " (" + sessions[i].getSkillName() +
                ", " + fmtDate(sessions[i].getScheduledAt()) +
                " " + fmtTime(sessions[i].getScheduledAt()) + ")"
            );
        }
        return sb.toString();
    }

    String fmtDate(long millis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(millis);
        int d = cal.get(Calendar.DAY_OF_MONTH);
        int m = cal.get(Calendar.MONTH) + 1;
        int y = cal.get(Calendar.YEAR);
        return two(d) + "-" + two(m) + "-" + y;
    }

    String fmtTime(long millis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(millis);
        int hour = cal.get(Calendar.HOUR_OF_DAY);
        int minute = cal.get(Calendar.MINUTE);
        String ampm = hour >= 12 ? "pm" : "am";
        int hour12 = hour % 12;
        if (hour12 == 0) hour12 = 12;
        return two(hour12) + ":" + two(minute) + " " + ampm;
    }

    int[] parseDateInput(String input) throws Exception {
        int firstDash = input.indexOf('-');
        int lastDash = input.lastIndexOf('-');
        if (firstDash <= 0 || lastDash <= firstDash) throw new Exception("Bad date");
        String ddStr = input.substring(0, firstDash);
        String mmStr = input.substring(firstDash + 1, lastDash);
        String yyStr = input.substring(lastDash + 1);
        if (ddStr.length() != 2 || mmStr.length() != 2 || yyStr.length() != 4) throw new Exception("Bad date");
        int dd = Integer.parseInt(ddStr);
        int mm = Integer.parseInt(mmStr);
        int yy = Integer.parseInt(yyStr);
        return new int[] { yy, mm, dd };
    }

    int[] parseTimeInput(String input) throws Exception {
        int colon = input.indexOf(':');
        if (colon <= 0 || colon != input.lastIndexOf(':')) throw new Exception("Bad time");
        String hhStr = input.substring(0, colon);
        String mmStr = input.substring(colon + 1);
        if (hhStr.length() != 2 || mmStr.length() != 2) throw new Exception("Bad time");
        int hh = Integer.parseInt(hhStr);
        int mm = Integer.parseInt(mmStr);
        if (hh < 0 || hh > 23 || mm < 0 || mm > 59) throw new Exception("Bad time");
        return new int[] { hh, mm };
    }

    long nowMs() {
        return System.currentTimeMillis();
    }

    long floorMin(long millis) {
        return millis - (millis % 60000L);
    }

    long todayStart() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    long buildMs(int year, int month, int day, int hour, int minute) throws Exception {
        Calendar cal = Calendar.getInstance();
        cal.setLenient(false);
        cal.set(year, month - 1, day, hour, minute, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    long addHours(long baseMillis, long hours) {
        return baseMillis + (hours * 60L * 60L * 1000L);
    }

    String two(int value) {
        if (value < 10) return "0" + value;
        return String.valueOf(value);
    }

    void seedSessions() {
        String[] topics = {
            "Internet Fundamentals & HTTP/HTTPS",
            "HTML Document Structure",
            "CSS Selectors & Typography",
            "Flexbox & Grid",
            "DOM & Events",
            "APIs & Async",
            "ES6 Modules",
            "SEO & Deployment"
        };

        String[] skills = {
            "HTML", "HTML", "CSS", "CSS",
            "JavaScript", "JavaScript", "JavaScript", "SEO"
        };

        String[] mentors = {
            "Riya", "Nina", "Priya", "Ahmed",
            "Neha", "Rohan", "Sam", "Aryan"
        };

        double[] ratings = {4.9, 4.8, 4.7, 4.9, 4.8, 4.7, 4.8, 4.9};
        long baseTime = futureBase();

        for (int i = 0; i < topics.length; i++) {
            addSessionToCatalog(new Session(
                nextSessionId++,
                skills[i],
                topics[i],
                mentors[i],
                ratings[i],
                addHours(baseTime, i * 2L)
            ));
        }
    }

    long futureBase() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    static class SkillArray {
        Skill[] items;
        int count;
        SkillArray(Skill[] items, int count) { this.items = items; this.count = count; }
    }

    static class SessionArray {
        Session[] items;
        int count;
        SessionArray(Session[] items, int count) { this.items = items; this.count = count; }
    }

    static class StringArray {
        String[] items;
        int count;
    }
}

class CreditManager {
    public void earnCredits(User user, int amount) {
        user.setCreditsEarned(user.getCreditsEarned() + amount);
        user.setTotalCredits(user.getTotalCredits() + amount);
    }

    public boolean spendCredits(User user, int amount) {
        if (user.getTotalCredits() < amount) return false;
        user.setCreditsSpent(user.getCreditsSpent() + amount);
        user.setTotalCredits(user.getTotalCredits() - amount);
        return true;
    }
}

class User {
    String name;
    String email;
    String password;

    Skill[] skillsToLearn;
    int learnCount;
    Skill[] skillsToTeach;
    int teachCount;

    Booking[] bookedSessions = new Booking[10];
    int bookedCount = 0;

    Session[] offeredTeachSessions = new Session[10];
    int offeredCount = 0;

    int creditsEarned = 0;
    int creditsSpent = 0;
    int totalCredits = 3;

    User(String name, String email, String password, Skill[] skillsToLearn, int learnCount, Skill[] skillsToTeach, int teachCount) {
        this.name = name;
        this.email = email;
        this.password = password;
        this.skillsToLearn = skillsToLearn;
        this.learnCount = learnCount;
        this.skillsToTeach = skillsToTeach;
        this.teachCount = teachCount;
    }

    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPassword() { return password; }

    public Skill[] getSkillsToLearn() { return skillsToLearn; }
    public int getSkillsToLearnCount() { return learnCount; }

    public Skill[] getSkillsToTeach() { return skillsToTeach; }
    public int getSkillsToTeachCount() { return teachCount; }

    public Booking[] getBookedSessions() { return bookedSessions; }
    public int getBookedSessionsCount() { return bookedCount; }

    public Session[] getOfferedTeachSessions() { return offeredTeachSessions; }
    public int getOfferedTeachSessionsCount() { return offeredCount; }

    public int getCreditsEarned() { return creditsEarned; }
    public void setCreditsEarned(int creditsEarned) { this.creditsEarned = creditsEarned; }

    public int getCreditsSpent() { return creditsSpent; }
    public void setCreditsSpent(int creditsSpent) { this.creditsSpent = creditsSpent; }

    public int getTotalCredits() { return totalCredits; }
    public void setTotalCredits(int totalCredits) { this.totalCredits = totalCredits; }

    public void setSkillsToLearn(Skill[] skills, int count) {
        this.skillsToLearn = skills;
        this.learnCount = count;
    }

    public void setSkillsToTeach(Skill[] skills, int count) {
        this.skillsToTeach = skills;
        this.teachCount = count;
    }

    public void addBooking(Booking booking) {
        if (bookedCount >= bookedSessions.length) {
            Booking[] expanded = new Booking[bookedSessions.length * 2];
            for (int i = 0; i < bookedSessions.length; i++) expanded[i] = bookedSessions[i];
            bookedSessions = expanded;
        }
        bookedSessions[bookedCount++] = booking;
    }

    public void addOfferedTeachSession(Session session) {
        if (offeredCount >= offeredTeachSessions.length) {
            Session[] expanded = new Session[offeredTeachSessions.length * 2];
            for (int i = 0; i < offeredTeachSessions.length; i++) expanded[i] = offeredTeachSessions[i];
            offeredTeachSessions = expanded;
        }
        offeredTeachSessions[offeredCount++] = session;
    }
}

class Skill {
    String name;
    String status;

    Skill(String name, String status) {
        this.name = name;
        this.status = status;
    }

    public String getName() { return name; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}

class Session {
    int id;
    String skillName;
    String topic;
    String mentorName;
    double rating;
    long scheduledAt;

    Session(int id, String skillName, String topic, String mentorName, double rating, long scheduledAt) {
        this.id = id;
        this.skillName = skillName;
        this.topic = topic;
        this.mentorName = mentorName;
        this.rating = rating;
        this.scheduledAt = scheduledAt;
    }

    public int getId() { return id; }
    public String getSkillName() { return skillName; }
    public String getTopic() { return topic; }
    public String getMentorName() { return mentorName; }
    public double getRating() { return rating; }
    public long getScheduledAt() { return scheduledAt; }
}

class Booking {
    int bookingId;
    Session session;
    long bookedAt;

    Booking(int bookingId, Session session, long bookedAt) {
        this.bookingId = bookingId;
        this.session = session;
        this.bookedAt = bookedAt;
    }

    public int getBookingId() { return bookingId; }
    public Session getSession() { return session; }
    public long getBookedAt() { return bookedAt; }
}

class ValidationException extends Exception {
    ValidationException(String message) {
        super(message);
    }
}

// Hash table with separate chaining (no Java collections)
class SimpleHashTable {
    HashNode[] buckets = new HashNode[53];

    void put(String key, int value) {
        if (key == null) return;
        String norm = key.trim().toLowerCase();
        int idx = hash(norm);
        HashNode cur = buckets[idx];
        while (cur != null) {
            if (cur.key.equals(norm)) {
                cur.value = value;
                return;
            }
            cur = cur.next;
        }
        HashNode node = new HashNode(norm, value);
        node.next = buckets[idx];
        buckets[idx] = node;
    }

    int get(String key) {
        if (key == null) return -1;
        String norm = key.trim().toLowerCase();
        int idx = hash(norm);
        HashNode cur = buckets[idx];
        while (cur != null) {
            if (cur.key.equals(norm)) return cur.value;
            cur = cur.next;
        }
        return -1;
    }

    int hash(String key) {
        int h = 0;
        for (int i = 0; i < key.length(); i++) {
            h = (h * 31 + key.charAt(i)) & 0x7fffffff;
        }
        return h % buckets.length;
    }

    static class HashNode {
        String key;
        int value;
        HashNode next;
        HashNode(String key, int value) { this.key = key; this.value = value; }
    }
}

// Simple Linked List (String) for tracking teach skills internally
class SimpleLinkedList {
    Node head;
    int size;

    public void add(String value) { //insertion at end in SLL
    Node node = new Node(value);
        if (head == null) {
            head = node;
        } else {
            Node cur = head;
            while (cur.next != null) {
                cur = cur.next;
            }
            cur.next = node;
        }
        size++;
    }

    public boolean remove(String value) { //deletion at any position in SLL
        if (head == null) return false;
        if (head.value.equals(value)) {
            head = head.next;
            size--;
            return true;
        }
        Node prev = head;
        Node cur = head.next;
        while (cur != null) {
            if (cur.value.equals(value)) {
                prev.next = cur.next;
                size--;
                return true;
            }
            prev = cur;
            cur = cur.next;
        }
        return false;
    }

    public boolean contains(String value) {
        Node cur = head;
        while (cur != null) {
            if (cur.value.equals(value)) return true;
            cur = cur.next;
        }
        return false;
    }

    public int size() {
        return size;
    }

    static class Node {
        String value;
        Node next;
        Node(String value) { this.value = value; }
    }
}

//  Stack (String) for tracking actions internally
class SimpleStack {
    StackNode top;

    public void push(String value) {
        StackNode node = new StackNode(value);
        node.next = top;
        top = node;
    }

    public String pop() {
        if (top == null) return null;
        String value = top.value;
        top = top.next;
        return value;
    }

    public boolean isEmpty() {
        return top == null;
    }

    static class StackNode {
        String value;
        StackNode next;
        StackNode(String value) {  //parametized constructor to initialize the value of the node
            this.value = value; }
    }
}

// Simple Queue (Session) for booking processing internally
class SimpleQueue {
    QueueNode front;
    QueueNode rear;

    public void enqueue(Session value) {  //insertion of node in sll using rear pointer in Queue
        QueueNode node = new QueueNode(value);
        if (rear == null) {
            front = node;
            rear = node;
        } else {
            rear.next = node;
            rear = node;
        }
    }

    public Session dequeue() {  //deletion of node in sll using front pointer in queue
        if (front == null) return null;
        Session value = front.value;
        front = front.next;
        if (front == null) rear = null;
        return value;
    }

    public boolean isEmpty() {
        return front == null;
    }

    static class QueueNode {
        Session value;
        QueueNode next;
        QueueNode(Session value) { this.value = value; }
    }
}
