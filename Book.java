public class Book implements Comparable<Book>{      //implements comparable to sort the book by title
   private String title;
   private String author;
   private String isbn;
   private int copies;

   public Book(String title, String author, String isbn, int copies){
    this.title=title;
    this.author=author;
    this.isbn=isbn;
    this.copies=copies;     
    }
    //getter
    public String getTitle() {
        return title;
    }
    public String getAuthor() {
        return author;
    }
    public String getIsbn() {
        return isbn;
    }
    public int getCopies() {
        return copies;
    }
    @Override
    public int compareTo(Book other) {
        return this.title.compareTo(other.title);
    }
}