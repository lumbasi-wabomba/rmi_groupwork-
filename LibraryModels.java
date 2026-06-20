import java.util.ArrayList;
import java.util.List;

final class LibraryModels {

    private LibraryModels() {
        // Utility holder.
    }
}

final class GenreRecord {
    final int id;
    final String name;
    final boolean active;

    GenreRecord(int id, String name, boolean active) {
        this.id = id;
        this.name = name;
        this.active = active;
    }

    String toLine() {
        return id + "|" + TextUtil.clean(name) + "|" + active;
    }

    static GenreRecord fromLine(String line) {
        String[] parts = line.split("\\|", -1);
        return new GenreRecord(Integer.parseInt(parts[0]), parts[1], Boolean.parseBoolean(parts[2]));
    }

    @Override
    public String toString() {
        return id + " - " + name;
    }
}

final class MovieRecord {
    final int id;
    final int genreId;
    final String title;
    final boolean active;

    MovieRecord(int id, int genreId, String title, boolean active) {
        this.id = id;
        this.genreId = genreId;
        this.title = title;
        this.active = active;
    }

    String toLine() {
        return id + "|" + genreId + "|" + TextUtil.clean(title) + "|" + active;
    }

  
    static MovieRecord fromLine(String line) {
        String[] parts = line.split("\\|", -1);
        return new MovieRecord(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), parts[2], Boolean.parseBoolean(parts[3]));
    }

    @Override
    public String toString() {
        return id + " - " + title;
    }
}

final class CustomerRecord {
    final int id;
    final String fullName;
    final String phone;
    final String email;
    final boolean active;

    CustomerRecord(int id, String fullName, String phone, String email, boolean active) {
        this.id = id;
        this.fullName = fullName;
        this.phone = phone;
        this.email = email;
        this.active = active;
    }
   
    String toLine() {
        return id + "|" + TextUtil.clean(fullName) + "|" + TextUtil.clean(phone) + "|" + TextUtil.clean(email) + "|" + active;
    }

   
    static CustomerRecord fromLine(String line) {
        String[] parts = line.split("\\|", -1);
        return new CustomerRecord(Integer.parseInt(parts[0]), parts[1], parts[2], parts[3], Boolean.parseBoolean(parts[4]));
    }

    @Override
    public String toString() {
        return id + " - " + fullName;
    }
}

final class RentalRecord {
    final int id;
    final int customerId;
    final int movieId;
    final boolean returned;

    RentalRecord(int id, int customerId, int movieId, boolean returned) {
        this.id = id;
        this.customerId = customerId;
        this.movieId = movieId;
        this.returned = returned;
    }

    String toLine() {
        return id + "|" + customerId + "|" + movieId + "|" + returned;
    }

    static RentalRecord fromLine(String line) {
        String[] parts = line.split("\\|", -1);
        return new RentalRecord(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Boolean.parseBoolean(parts[3]));
    }

    @Override
    public String toString() {
        return "Rental " + id + " - movie " + movieId;
    }
}

final class TextUtil {

    private TextUtil() {
        // Utility class.
    }

   
    static String clean(String value) {
        return value == null ? "" : value.replace('|', '/').replace('\n', ' ').replace('\r', ' ').trim();
    }

    static <T> List<T> copyOf(List<T> source) {
        return source == null ? new ArrayList<>() : new ArrayList<>(source);
    }
}
