package com.anurag.library;

import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class Library {
    private static final int LOAN_DAYS = 14;
    private static final double FINE_PER_DAY = 5.0;

    public void addBook(String title, String author, int copies) throws SQLException {
        String sql = "INSERT INTO books(title, author, total_copies, available_copies) VALUES(?,?,?,?)";
        try (Connection con = Database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, title);
            ps.setString(2, author);
            ps.setInt(3, copies);
            ps.setInt(4, copies);
            ps.executeUpdate();
        }
    }

    public List<Book> searchBooks(String keyword) throws SQLException {
        String sql = "SELECT * FROM books WHERE LOWER(title) LIKE LOWER(?) OR LOWER(author) LIKE LOWER(?) ORDER BY title";
        List<Book> result = new ArrayList<>();
        try (Connection con = Database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            String pattern = "%" + keyword + "%";
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new Book(rs.getInt("id"), rs.getString("title"), rs.getString("author"),
                            rs.getInt("total_copies"), rs.getInt("available_copies")));
                }
            }
        }
        return result;
    }

    public List<Book> getAllBooks() throws SQLException {
        return searchBooks("");
    }

    public boolean deleteBook(int bookId) throws SQLException {
        String activeSql = "SELECT COUNT(*) FROM issued_books WHERE book_id=? AND return_date IS NULL";
        try (Connection con = Database.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement(activeSql)) {
                ps.setInt(1, bookId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) return false;
                }
            }
            try (PreparedStatement ps = con.prepareStatement("DELETE FROM books WHERE id=?")) {
                ps.setInt(1, bookId);
                return ps.executeUpdate() > 0;
            }
        }
    }

    public void addMember(String name, String email) throws SQLException {
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement("INSERT INTO members(name,email) VALUES(?,?)")) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.executeUpdate();
        }
    }

    public List<Member> getAllMembers() throws SQLException {
        List<Member> result = new ArrayList<>();
        String sql = "SELECT id,name,email FROM members ORDER BY name";
        try (Connection con = Database.getConnection(); PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(new Member(rs.getInt("id"), rs.getString("name"), rs.getString("email")));
        }
        return result;
    }

    public boolean issueBook(int bookId, int memberId) throws SQLException {
        String update = "UPDATE books SET available_copies=available_copies-1 WHERE id=? AND available_copies>0";
        String insert = "INSERT INTO issued_books(book_id,member_id,issue_date,due_date) VALUES(?,?,?,?)";

        try (Connection con = Database.getConnection()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement check = con.prepareStatement("SELECT id FROM members WHERE id=?")) {
                    check.setInt(1, memberId);
                    try (ResultSet rs = check.executeQuery()) {
                        if (!rs.next()) {
                            con.rollback();
                            return false;
                        }
                    }
                }

                int changed;
                try (PreparedStatement ps = con.prepareStatement(update)) {
                    ps.setInt(1, bookId);
                    changed = ps.executeUpdate();
                }
                if (changed == 0) {
                    con.rollback();
                    return false;
                }

                LocalDate today = LocalDate.now();
                try (PreparedStatement ps = con.prepareStatement(insert)) {
                    ps.setInt(1, bookId);
                    ps.setInt(2, memberId);
                    ps.setString(3, today.toString());
                    ps.setString(4, today.plusDays(LOAN_DAYS).toString());
                    ps.executeUpdate();
                }
                con.commit();
                return true;
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    // Returns -1 when the issue ID is not an active issue; otherwise returns the fine.
    public double returnBook(int issueId) throws SQLException {
        try (Connection con = Database.getConnection()) {
            con.setAutoCommit(false);
            try {
                int bookId;
                LocalDate dueDate;
                String find = "SELECT book_id,due_date FROM issued_books WHERE id=? AND return_date IS NULL";
                try (PreparedStatement ps = con.prepareStatement(find)) {
                    ps.setInt(1, issueId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            con.rollback();
                            return -1;
                        }
                        bookId = rs.getInt("book_id");
                        dueDate = LocalDate.parse(rs.getString("due_date"));
                    }
                }

                LocalDate today = LocalDate.now();
                long daysLate = Math.max(0, ChronoUnit.DAYS.between(dueDate, today));
                double fine = daysLate * FINE_PER_DAY;

                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE issued_books SET return_date=?,fine=? WHERE id=? AND return_date IS NULL")) {
                    ps.setString(1, today.toString());
                    ps.setDouble(2, fine);
                    ps.setInt(3, issueId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE books SET available_copies=available_copies+1 WHERE id=?")) {
                    ps.setInt(1, bookId);
                    ps.executeUpdate();
                }
                con.commit();
                return fine;
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    public void showActiveIssues() throws SQLException {
        String sql = "SELECT ib.id,b.title,m.name,ib.issue_date,ib.due_date " +
                "FROM issued_books ib JOIN books b ON b.id=ib.book_id " +
                "JOIN members m ON m.id=ib.member_id WHERE ib.return_date IS NULL ORDER BY ib.due_date";
        try (Connection con = Database.getConnection(); PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            boolean found = false;
            System.out.println("\n--- Active Issues ---");
            while (rs.next()) {
                found = true;
                System.out.printf("Issue ID: %d | Book: %s | Member: %s | Issued: %s | Due: %s%n",
                        rs.getInt("id"), rs.getString("title"), rs.getString("name"),
                        rs.getString("issue_date"), rs.getString("due_date"));
            }
            if (!found) System.out.println("No active issues.");
        }
    }

    public void showOverdueBooks() throws SQLException {
        String sql = "SELECT ib.id,b.title,m.name,ib.due_date," +
                "CAST(julianday('now','localtime')-julianday(ib.due_date) AS INTEGER) AS days_late " +
                "FROM issued_books ib JOIN books b ON b.id=ib.book_id " +
                "JOIN members m ON m.id=ib.member_id " +
                "WHERE ib.return_date IS NULL AND date(ib.due_date)<date('now','localtime') ORDER BY ib.due_date";
        try (Connection con = Database.getConnection(); PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            boolean found = false;
            System.out.println("\n--- Overdue Books (Rs. 5 per day) ---");
            while (rs.next()) {
                found = true;
                int days = rs.getInt("days_late");
                System.out.printf("Issue ID: %d | Book: %s | Member: %s | Due: %s | Late days: %d | Fine: Rs. %.2f%n",
                        rs.getInt("id"), rs.getString("title"), rs.getString("name"),
                        rs.getString("due_date"), days, days * FINE_PER_DAY);
            }
            if (!found) System.out.println("No overdue books.");
        }
    }
}
