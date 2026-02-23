import java.util.*;
import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class LibraryBookTracker {

    public static void main(String[] args) {

        // counters for statistics
        int validRecords = 0;
        int errorCount = 0;
        int booksAdded = 0;
        int searchResults = 0;

        // we need this outside try so we can use it in finally
        File catalogFile = null;

        try {
            // make sure user entered 2 arguments
            if (args.length < 2) {
                throw new InsufficientArgumentsException("Please provide a catalog file and an operation.");
            }

            // check if file name ends with .txt
            if (!args[0].endsWith(".txt")) {
                throw new InvalidFileNameException("File name must end with .txt");
            }

            catalogFile = new File(args[0]);

            // create folder/file if not found
            File parentFolder = catalogFile.getParentFile();
            if (parentFolder != null && !parentFolder.exists()) {
                parentFolder.mkdirs();
            }
            if (!catalogFile.exists()) {
                catalogFile.createNewFile();
                System.out.println("Created new file: " + args[0]);
            }

            // read file and save valid books
            ArrayList<Book> bookList = new ArrayList<Book>();

            BufferedReader reader = new BufferedReader(new FileReader(catalogFile));
            String line = reader.readLine();

            while (line != null) {
                // ignore empty lines
                if (!line.trim().equals("")) {
                    try {
                        Book b = parseBook(line); // convert line to Book object
                        bookList.add(b);
                        validRecords++;
                    } catch (BookCatalogException e) {
                        // if line is wrong, log it and continue
                        errorCount++;
                        writeToLog(catalogFile, line, e);
                        System.out.println("Skipping bad line: " + e.getMessage());
                    }
                }
                line = reader.readLine();
            }
            reader.close();

            // get user operation
            String operation = args[1];

            // check if operation is new book (4 parts separated by colons)
            String[] checkParts = operation.split(":", -1);

            if (checkParts.length == 4 && !operation.matches("\\d{13}")) {
                // add new book
                Book newBook;
                try {
                    newBook = parseBook(operation);
                } catch (BookCatalogException e) {
                    errorCount++;
                    writeToLog(catalogFile, operation, e);
                    throw e;
                }

                bookList.add(newBook);
                booksAdded = 1;

                // bubble sort books by title
                for (int i = 0; i < bookList.size() - 1; i++) {
                    for (int j = i + 1; j < bookList.size(); j++) {
                        if (bookList.get(i).getTitle().toLowerCase()
                                .compareTo(bookList.get(j).getTitle().toLowerCase()) > 0) {
                            Book temp = bookList.get(i);
                            bookList.set(i, bookList.get(j));
                            bookList.set(j, temp);
                        }
                    }
                }

                // save updated catalog
                BufferedWriter writer = new BufferedWriter(new FileWriter(catalogFile));
                for (Book b : bookList) {
                    writer.write(b.toString());
                    writer.newLine();
                }
                writer.close();

                System.out.println("Book added successfully!");
                // print the new book
                ArrayList<Book> added = new ArrayList<Book>();
                added.add(newBook);
                printBooks(added);

            } else if (operation.matches("\\d{13}")) {
                // search by ISBN
                ArrayList<Book> found = new ArrayList<Book>();
                for (int i = 0; i < bookList.size(); i++) {
                    if (bookList.get(i).getIsbn().equals(operation)) {
                        found.add(bookList.get(i));
                    }
                }

                if (found.size() > 1) {
                    throw new DuplicateISBNException("Found more than one book with ISBN: " + operation);
                } else if (found.size() == 1) {
                    searchResults = 1;
                    System.out.println("Book found:");
                    printBooks(found);
                } else {
                    System.out.println("No book found with that ISBN.");
                }

            } else {
                // search by title
                System.out.println("Search results for: " + operation);
                ArrayList<Book> found = new ArrayList<Book>();
                for (int i = 0; i < bookList.size(); i++) {
                    if (bookList.get(i).getTitle().toLowerCase().contains(operation.toLowerCase())) {
                        found.add(bookList.get(i));
                    }
                }

                searchResults = found.size();

                if (found.size() == 0) {
                    System.out.println("No books found with that title.");
                } else {
                    printBooks(found);
                }
            }

        } catch (InsufficientArgumentsException e) {
            System.out.println("Error: " + e.getMessage());
            errorCount++;
        } catch (InvalidFileNameException e) {
            System.out.println("Error: " + e.getMessage());
            errorCount++;
        } catch (DuplicateISBNException e) {
            System.out.println("Error: " + e.getMessage());
            errorCount++;
            if (catalogFile != null) writeToLog(catalogFile, args[1], e);
        } catch (BookCatalogException e) {
            System.out.println("Error: " + e.getMessage());
            errorCount++;
        } catch (IOException e) {
            System.out.println("File error: " + e.getMessage());
            errorCount++;
        } finally {
            // always print statistics
            System.out.println();
            System.out.println("Number of valid records processed: " + validRecords);
            System.out.println("Number of search results: " + searchResults);
            System.out.println("Number of books added: " + booksAdded);
            System.out.println("Number of errors encountered: " + errorCount);
            System.out.println();
            System.out.println("Thank you for using the Library Book Tracker.");
        }
    }

    // convert a line into a Book object
    static Book parseBook(String line) throws MalformedBookEntryException, InvalidISBNException {
        String[] parts = line.split(":", -1);

        if (parts.length != 4) {
            throw new MalformedBookEntryException("Line does not have 4 fields: " + line);
        }

        String title = parts[0].trim();
        String author = parts[1].trim();
        String isbn = parts[2].trim();
        String copiesStr = parts[3].trim();

        if (title.isEmpty()) throw new MalformedBookEntryException("Title is empty");
        if (author.isEmpty()) throw new MalformedBookEntryException("Author is empty");
        if (!isbn.matches("\\d{13}")) throw new InvalidISBNException("ISBN must be 13 digits, got: " + isbn);

        int copies;
        try {
            copies = Integer.parseInt(copiesStr);
        } catch (NumberFormatException e) {
            throw new MalformedBookEntryException("Copies is not a number: " + copiesStr);
        }
        if (copies <= 0) throw new MalformedBookEntryException("Copies must be greater than 0");

        return new Book(title, author, isbn, copies);
    }

    // write error to log file
    static void writeToLog(File catalogFile, String badText, Exception e) {
        try {
            File logFile = new File(catalogFile.getAbsoluteFile().getParentFile(), "error_log.txt");
            String time = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);

            BufferedWriter writer = new BufferedWriter(new FileWriter(logFile, true));
            writer.write("[" + time + "] INVALID ENTRY: \"" + badText + "\"");
            writer.newLine();
            writer.write("    " + e.getClass().getSimpleName() + ": " + e.getMessage());
            writer.newLine();
            writer.close();
        } catch (IOException io) {
            System.out.println("Could not write to log file: " + io.getMessage());
        }
    }

    // print list of books in aligned columns
    static void printBooks(ArrayList<Book> list) {
        System.out.printf("%-30s %-20s %-15s %5s%n", "Title", "Author", "ISBN", "Copies");
        for (int i = 0; i < list.size(); i++) {
            System.out.printf("%-30s %-20s %-15s %5d%n",
                    list.get(i).getTitle(),
                    list.get(i).getAuthor(),
                    list.get(i).getIsbn(),
                    list.get(i).getCopies());
        }
    }
}
