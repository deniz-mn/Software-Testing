package com.example.screenlog.repository;

import com.example.screenlog.domain.model.MediaTitle;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public class InMemoryMediaTitleRepository implements MediaTitleRepository {
    private final Map<String, MediaTitle> titles;

    public InMemoryMediaTitleRepository() {
        List<MediaTitle> seedTitles = List.of(
                new MediaTitle("arrival", "Arrival", "Movie", "Sci-Fi", 2016, 116, 7.9, "Denis Villeneuve",
                        "A linguist works with the military to communicate with mysterious visitors."),
                new MediaTitle("interstellar", "Interstellar", "Movie", "Sci-Fi", 2014, 169, 8.7, "Christopher Nolan",
                        "A team travels beyond this galaxy to discover whether mankind has a future among the stars."),
                new MediaTitle("dune-part-two", "Dune: Part Two", "Movie", "Sci-Fi", 2024, 166, 8.5, "Denis Villeneuve",
                        "Paul Atreides unites with Chani and the Fremen while seeking revenge."),
                new MediaTitle("parasite", "Parasite", "Movie", "Thriller", 2019, 132, 8.5, "Bong Joon-ho",
                        "A poor family finds an opportunity to become involved with a wealthy household."),
                new MediaTitle("spirited-away", "Spirited Away", "Movie", "Animation", 2001, 125, 8.6, "Hayao Miyazaki",
                        "A young girl enters a mysterious world of spirits and must find a way home."),
                new MediaTitle("knives-out", "Knives Out", "Movie", "Mystery", 2019, 130, 7.9, "Rian Johnson",
                        "A detective investigates the death of a celebrated mystery novelist."),
                new MediaTitle("the-social-network", "The Social Network", "Movie", "Drama", 2010, 120, 7.8, "David Fincher",
                        "The story of the people and disputes behind the creation of a social network."),
                new MediaTitle("mad-max-fury-road", "Mad Max: Fury Road", "Movie", "Action", 2015, 120, 8.1, "George Miller",
                        "In a post-apocalyptic desert, a group attempts a dangerous escape."),
                new MediaTitle("get-out", "Get Out", "Movie", "Horror", 2017, 104, 7.8, "Jordan Peele",
                        "A weekend visit to meet a partner's family turns into an unsettling mystery."),
                new MediaTitle("everything-everywhere", "Everything Everywhere All at Once", "Movie", "Sci-Fi", 2022, 139, 7.8,
                        "Daniel Kwan and Daniel Scheinert",
                        "An exhausted laundromat owner discovers that she can access other versions of her life."),
                new MediaTitle("breaking-bad", "Breaking Bad", "TV Show", "Drama", 2008, 47, 9.5, "Vince Gilligan",
                        "A chemistry teacher turns to manufacturing illegal drugs after a life-changing diagnosis."),
                new MediaTitle("dark", "Dark", "TV Show", "Sci-Fi", 2017, 55, 8.7, "Baran bo Odar and Jantje Friese",
                        "A disappearance exposes the secrets and connections of four families across generations."),
                new MediaTitle("the-bear", "The Bear", "TV Show", "Drama", 2022, 35, 8.5, "Christopher Storer",
                        "A young chef returns to Chicago to run his family's struggling sandwich shop."),
                new MediaTitle("severance", "Severance", "TV Show", "Thriller", 2022, 50, 8.7, "Dan Erickson",
                        "Employees undergo a procedure that separates their work memories from their personal lives.")
        );
        this.titles = seedTitles.stream().collect(Collectors.toUnmodifiableMap(MediaTitle::id, Function.identity()));
    }

    @Override
    public List<MediaTitle> findAll() {
        return List.copyOf(titles.values()).stream()
                .sorted((left, right) -> left.title().compareToIgnoreCase(right.title()))
                .toList();
    }

    @Override
    public Optional<MediaTitle> findById(String id) {
        return Optional.ofNullable(titles.get(id));
    }
}
