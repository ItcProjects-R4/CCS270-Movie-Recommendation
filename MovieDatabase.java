// File: MovieDatabase.java
// Role: Student 1. Only change: typo "Intersteller" -> "Interstellar".

//s1


import java.util.ArrayList;
import java.util.Arrays;

public class MovieDatabase {

    public static ArrayList<Movie> getMovies() {

        ArrayList<Movie> movies = new ArrayList<Movie>();

        movies.add(new Movie("Jumanji",
                new ArrayList<String>(Arrays.asList("Adventure", "Action"))));

        movies.add(new Movie("Home Alone",
                new ArrayList<String>(Arrays.asList("Comedy", "Family"))));

        movies.add(new Movie("Jurassic Park",
                new ArrayList<String>(Arrays.asList("Science Fiction", "Adventure"))));

        movies.add(new Movie("Prisoners",
                new ArrayList<String>(Arrays.asList("Mystery", "Drama"))));

        movies.add(new Movie("Inception",
                new ArrayList<String>(Arrays.asList("Action", "Thriller"))));

        movies.add(new Movie("About Time",
                new ArrayList<String>(Arrays.asList("Comedy", "Romance"))));

        movies.add(new Movie("Aladdin",
                new ArrayList<String>(Arrays.asList("Fantasy", "Adventure"))));

        movies.add(new Movie("Yes Day",
                new ArrayList<String>(Arrays.asList("Family", "Comedy"))));

        movies.add(new Movie("Knives Out",
                new ArrayList<String>(Arrays.asList("Mystery", "Thriller"))));

        movies.add(new Movie("Cast Away",
                new ArrayList<String>(Arrays.asList("Drama", "Adventure"))));

        movies.add(new Movie("Interstellar",
                new ArrayList<String>(Arrays.asList("Science Fiction", "Action"))));

        movies.add(new Movie("Titanic",
                new ArrayList<String>(Arrays.asList("Romance", "Drama"))));

        movies.add(new Movie("Tangled",
                new ArrayList<String>(Arrays.asList("Fantasy", "Family"))));

        movies.add(new Movie("21 Jump Street",
                new ArrayList<String>(Arrays.asList("Comedy", "Action"))));

        movies.add(new Movie("Mission:Impossible",
                new ArrayList<String>(Arrays.asList("Thriller", "Action"))));

        return movies;
    }

}
