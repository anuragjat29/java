package com.anurag.library;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

public class Main {
    private static final Scanner scanner = new Scanner(System.in);
    private static final Library library = new Library();

    public static void main(String[] args) {
        try {
            Database.initialize();
            System.out.println("Library Management System - database ready");

            boolean running = true;
            while (running) {
                showMenu();
                int choice = readInt("Enter choice: ");
                try {
                    switch (choice) {
                        case 1 -> addBook();
                        case 2 -> searchBooks();
                        case 3 -> deleteBook();
                        case 4 -> addMember();
                        case 5 -> showMembers();
                        case 6 -> issueBook();
                        case 7 -> returnBook();
                        case 8 -> library.showActiveIssues();
                        case 9 -> library.showOverdueBooks();
                        case 0 -> {
                            running = false;
                            System.out.println("Goodbye!");
                        }
                        default -> System.out.println("Invalid choice.");
                    }
                } catch (SQLException ex) {
                    System.out.println("Database error: " + ex.getMessage());
                }
            }
        } catch (SQLException ex) {
            System.out.println("Could not start application: " + ex.getMessage());
        }
    }

    private static void showMenu() {
        System.out.println("\n========== LIBRARY MENU ==========");
        System.out.println("1. Add book");
        System.out.println("2. Search/list books");
        System.out.println("3. Delete book");
        System.out.println("4. Add member");
        System.out.println("5. Show members");
        System.out.println("6. Issue book");
        System.out.println("7. Return book");
        System.out.println("8. Show active issues");
        System.out.println("9. Show overdue books and fines");
        System.out.println("0. Exit");
    }

    private static void addBook() throws SQLException {
        String title = readText("Title: ");
        String author = readText("Author: ");
        int copies = readInt("Copies: ");
        if (title.isBlank() || author.isBlank() || copies <= 0) {
            System.out.println("Enter a title, author and a positive copy count.");
            return;
        }
        library.addBook(title, author, copies);
        System.out.println("Book added.");
    }

    private static void searchBooks() throws SQLException {
        String keyword = readText("Search title/author (blank lists all): ");
        List<Book> books = library.searchBooks(keyword);
        if (books.isEmpty()) System.out.println("No books found.");
        else books.forEach(System.out::println);
    }

    private static void deleteBook() throws SQLException {
        int id = readInt("Book ID: ");
        System.out.println(library.deleteBook(id) ? "Book deleted." :
                "Book not found or it has an active issue.");
    }

    private static void addMember() throws SQLException {
        String name = readText("Member name: ");
        String email = readText("Member email: ");
        if (name.isBlank() || email.isBlank()) {
            System.out.println("Name and email cannot be empty.");
            return;
        }
        library.addMember(name, email);
        System.out.println("Member added.");
    }

    private static void showMembers() throws SQLException {
        List<Member> members = library.getAllMembers();
        if (members.isEmpty()) System.out.println("No members found.");
        else members.forEach(System.out::println);
    }

    private static void issueBook() throws SQLException {
        int bookId = readInt("Book ID: ");
        int memberId = readInt("Member ID: ");
        if (library.issueBook(bookId, memberId))
            System.out.println("Book issued. Return within 14 days.");
        else
            System.out.println("Could not issue. Check IDs and available copies.");
    }

    private static void returnBook() throws SQLException {
        int issueId = readInt("Issue ID: ");
        double fine = library.returnBook(issueId);
        if (fine < 0) System.out.println("Active issue not found.");
        else System.out.printf("Book returned. Fine: Rs. %.2f%n", fine);
    }

    private static String readText(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException ex) {
                System.out.println("Enter a valid integer.");
            }
        }
    }
}
