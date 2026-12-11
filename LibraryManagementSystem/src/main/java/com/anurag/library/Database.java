package com.anurag.library;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public final class Database {
    private static final String URL = "jdbc:sqlite:library.db";

    private Database() {}

    public static Connection getConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(URL);
        try (Statement st = connection.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        return connection;
    }

    public static void initialize() throws SQLException {
        String books = "CREATE TABLE IF NOT EXISTS books (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "title TEXT NOT NULL, author TEXT NOT NULL, " +
                "total_copies INTEGER NOT NULL CHECK(total_copies >= 0), " +
                "available_copies INTEGER NOT NULL CHECK(available_copies >= 0 AND available_copies <= total_copies))";

        String members = "CREATE TABLE IF NOT EXISTS members (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, email TEXT NOT NULL UNIQUE)";

        String issues = "CREATE TABLE IF NOT EXISTS issued_books (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, book_id INTEGER NOT NULL, member_id INTEGER NOT NULL, " +
                "issue_date TEXT NOT NULL, due_date TEXT NOT NULL, return_date TEXT, fine REAL NOT NULL DEFAULT 0, " +
                "FOREIGN KEY(book_id) REFERENCES books(id), FOREIGN KEY(member_id) REFERENCES members(id))";

        try (Connection con = getConnection(); Statement st = con.createStatement()) {
            st.execute(books);
            st.execute(members);
            st.execute(issues);
        }
    }
}
