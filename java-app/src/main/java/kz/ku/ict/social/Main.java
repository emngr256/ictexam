package kz.ku.ict.social;

import kz.ku.ict.social.exception.EntityNotFoundException;
import kz.ku.ict.social.exception.RepositoryException;
import kz.ku.ict.social.model.Comment;
import kz.ku.ict.social.model.CommentStatus;
import kz.ku.ict.social.repository.CommentRepository;
import kz.ku.ict.social.repository.MongoCommentRepository;
import kz.ku.ict.social.repository.PostgresCommentRepository;
import kz.ku.ict.social.service.CommentService;

import java.util.List;
import java.util.Scanner;

/**
 * [EN] Console entry point for Topic #7: Comment in a Social Media App.
 *      Demonstrates OOP, Repository Pattern abstraction, and live switching between
 *      PostgreSQL and MongoDB without modifying business logic in {@link CommentService}.
 * [RU] Консольная точка входа для Темы №7: Комментарий в социальной сети.
 *      Демонстрирует ООП, абстракцию паттерна «Репозиторий» и переключение между
 *      PostgreSQL и MongoDB в реальном времени без изменения бизнес-логики в {@link CommentService}.
 */
public class Main {

    public static void main(String[] args) {
        // [EN] Instantiate both concrete repository implementations once
        // [RU] Создаем экземпляры обеих конкретных реализаций репозитория
        PostgresCommentRepository postgresRepo = new PostgresCommentRepository();
        MongoCommentRepository mongoRepo = new MongoCommentRepository();

        // [EN] Default active repository is PostgreSQL (can be switched at any time)
        // [RU] Активный репозиторий по умолчанию — PostgreSQL (можно переключить в любой момент)
        CommentRepository activeRepo = postgresRepo;
        try {
            activeRepo.initializeStorage();
        } catch (RepositoryException ex) {
            System.out.println("[WARN] Initial PostgreSQL check failed: " + ex.getMessage());
        }

        // [EN] CommentService receives the interface type CommentRepository (polymorphism)
        // [RU] CommentService принимает интерфейсный тип CommentRepository (полиморфизм)
        CommentService service = new CommentService(activeRepo);

        // [EN] Support non-interactive "--demo" mode for automated CRUD verification
        // [RU] Поддержка неинтерактивного режима "--demo" для автоматической проверки CRUD
        if (args.length > 0 && "--demo".equalsIgnoreCase(args[0])) {
            runAutomatedDemo(service);
            postgresRepo.close();
            mongoRepo.close();
            return;
        }

        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        printBanner();

        while (running) {
            printMenu(service);
            String choice = scanner.nextLine().trim();

            try {
                switch (choice) {
                    case "1" -> switchBackend(scanner, service, postgresRepo, mongoRepo);
                    case "2" -> listAllComments(service);
                    case "3" -> findCommentById(scanner, service);
                    case "4" -> findCommentsByPost(scanner, service);
                    case "5" -> findCommentsByAuthor(scanner, service);
                    case "6" -> createNewComment(scanner, service);
                    case "7" -> updateExistingComment(scanner, service);
                    case "8" -> likeComment(scanner, service);
                    case "9" -> deleteComment(scanner, service);
                    case "10" -> runAutomatedDemo(service);
                    case "0" -> {
                        running = false;
                        System.out.println("Exiting Social Media Comment Manager. Goodbye!");
                    }
                    default -> System.out.println("[!] Invalid option. Please enter a number from 0 to 10.");
                }
            } catch (EntityNotFoundException | IllegalArgumentException ex) {
                System.out.println("[VALIDATION / NOT FOUND] " + ex.getMessage());
            } catch (RepositoryException ex) {
                System.out.println("[DATABASE ERROR] " + ex.getMessage());
            }
        }

        postgresRepo.close();
        mongoRepo.close();
        scanner.close();
    }

    private static void printBanner() {
        System.out.println("=================================================================");
        System.out.println("   SOCIAL MEDIA COMMENT MANAGER (JAVA + REPOSITORY PATTERN)");
        System.out.println("   Topic #7: Comment in a Social Media App | Student: Alan B.");
        System.out.println("=================================================================");
    }

    private static void printMenu(CommentService service) {
        System.out.println();
        System.out.println("Active Repository: [" + service.getActiveBackendName() + "]");
        System.out.println("-----------------------------------------------------------------");
        System.out.println(" 1. Switch Database Repository (PostgreSQL <-> MongoDB)");
        System.out.println(" 2. List All Comments");
        System.out.println(" 3. Find Comment by ID");
        System.out.println(" 4. Find Comments by Post ID");
        System.out.println(" 5. Find Comments by Author");
        System.out.println(" 6. Create New Comment (CREATE)");
        System.out.println(" 7. Update Comment Content / Status (UPDATE)");
        System.out.println(" 8. Like a Comment (+1 Like)");
        System.out.println(" 9. Delete Comment by ID (DELETE)");
        System.out.println("10. Run Full CRUD Smoke Test on Active Repository");
        System.out.println(" 0. Exit");
        System.out.print("Choose an action: ");
    }

    // [EN] Demonstrates switching repository implementations without altering CommentService
    // [RU] Демонстрирует переключение реализаций репозитория без изменения CommentService
    private static void switchBackend(
        Scanner scanner,
        CommentService service,
        PostgresCommentRepository postgresRepo,
        MongoCommentRepository mongoRepo
    ) {
        System.out.println("Select Repository Backend:");
        System.out.println("  1) PostgreSQL (JDBC)");
        System.out.println("  2) MongoDB (Document Store)");
        System.out.print("Choice: ");
        String option = scanner.nextLine().trim();

        CommentRepository target = "2".equals(option) ? mongoRepo : postgresRepo;
        target.initializeStorage();
        service.setRepository(target);
        System.out.println("[OK] Switched active repository to: " + service.getActiveBackendName());
    }

    private static void listAllComments(CommentService service) {
        List<Comment> comments = service.getAllComments();
        System.out.println("\n--- Comments in " + service.getActiveBackendName() + " (Total: " + comments.size() + ") ---");
        if (comments.isEmpty()) {
            System.out.println("(no comments found)");
            return;
        }
        for (Comment c : comments) {
            System.out.println(c.toFormattedRow());
        }
    }

    private static void findCommentById(Scanner scanner, CommentService service) {
        int id = readPositiveInt(scanner, "Enter Comment ID: ");
        Comment comment = service.getCommentById(id);
        System.out.println("Found: " + comment);
    }

    private static void findCommentsByPost(Scanner scanner, CommentService service) {
        int postId = readPositiveInt(scanner, "Enter Post ID: ");
        List<Comment> comments = service.getCommentsByPostId(postId);
        System.out.println("Comments for Post #" + postId + " (" + comments.size() + "):");
        comments.forEach(c -> System.out.println("  " + c.toFormattedRow()));
    }

    private static void findCommentsByAuthor(Scanner scanner, CommentService service) {
        System.out.print("Enter Author Username (e.g., @alan_b): ");
        String author = scanner.nextLine().trim();
        List<Comment> comments = service.getCommentsByAuthor(author);
        System.out.println("Comments by " + author + " (" + comments.size() + "):");
        comments.forEach(c -> System.out.println("  " + c.toFormattedRow()));
    }

    private static void createNewComment(Scanner scanner, CommentService service) {
        int postId = readPositiveInt(scanner, "Post ID (e.g., 101): ");
        System.out.print("Author Username (e.g., @alan_b): ");
        String author = scanner.nextLine().trim();
        System.out.print("Comment Content: ");
        String content = scanner.nextLine().trim();
        System.out.print("Parent Comment ID (press Enter for top-level comment): ");
        String parentRaw = scanner.nextLine().trim();
        Integer parentId = parentRaw.isEmpty() ? null : Integer.parseInt(parentRaw);

        Comment created = service.createComment(postId, author, content, parentId);
        System.out.println("[CREATED] " + created);
    }

    private static void updateExistingComment(Scanner scanner, CommentService service) {
        int id = readPositiveInt(scanner, "Comment ID to update: ");
        System.out.print("New Content (leave blank to keep existing): ");
        String newContent = scanner.nextLine();
        System.out.print("New Status [ACTIVE, EDITED, FLAGGED, HIDDEN] (leave blank to keep/auto): ");
        String statusInput = scanner.nextLine().trim();
        CommentStatus status = statusInput.isEmpty() ? null : CommentStatus.fromString(statusInput);

        Comment updated = service.updateComment(id, newContent, status);
        System.out.println("[UPDATED] " + updated);
    }

    private static void likeComment(Scanner scanner, CommentService service) {
        int id = readPositiveInt(scanner, "Comment ID to like: ");
        Comment updated = service.likeComment(id);
        System.out.println("[LIKED] ID=" + updated.getId() + " now has " + updated.getLikesCount() + " likes.");
    }

    private static void deleteComment(Scanner scanner, CommentService service) {
        int id = readPositiveInt(scanner, "Comment ID to delete: ");
        service.deleteComment(id);
        System.out.println("[DELETED] Comment #" + id + " removed from " + service.getActiveBackendName());
    }

    /**
     * [EN] Executes a non-destructive end-to-end CRUD demonstration cycle on the active repository.
     * [RU] Выполняет демонстрационный цикл CRUD (создание, чтение, обновление, лайк, удаление) в активной БД.
     */
    private static void runAutomatedDemo(CommentService service) {
        System.out.println("\n=== Running Automated CRUD Smoke Test on " + service.getActiveBackendName() + " ===");
        long beforeCount = service.countComments();
        System.out.println("1) Initial record count: " + beforeCount);

        Comment created = service.createComment(777, "@demo_tester", "Automated Repository Pattern verification!", null);
        System.out.println("2) CREATE -> " + created);

        Comment fetched = service.getCommentById(created.getId());
        System.out.println("3) READ BY ID -> " + fetched.toFormattedRow());

        Comment liked = service.likeComment(created.getId());
        System.out.println("4) LIKE (+1) -> likesCount=" + liked.getLikesCount());

        Comment updated = service.updateComment(created.getId(), "Updated content via CommentService!", CommentStatus.EDITED);
        System.out.println("5) UPDATE -> status=" + updated.getStatus() + ", content=\"" + updated.getContent() + "\"");

        service.deleteComment(created.getId());
        long afterCount = service.countComments();
        System.out.println("6) DELETE -> Removed ID=" + created.getId() + ". Final record count: " + afterCount);
        System.out.println("=== CRUD Smoke Test Completed Successfully ===");
    }

    private static int readPositiveInt(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String raw = scanner.nextLine().trim();
            try {
                int val = Integer.parseInt(raw);
                if (val > 0) {
                    return val;
                }
                System.out.println("[!] Please enter a positive integer.");
            } catch (NumberFormatException ex) {
                System.out.println("[!] Invalid number. Try again.");
            }
        }
    }
}
