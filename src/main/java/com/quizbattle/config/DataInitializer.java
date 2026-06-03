package com.quizbattle.config;

import com.quizbattle.entity.Question;
import com.quizbattle.repository.QuestionRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.List;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner seedQuestions(QuestionRepository repo) {
        return args -> {
            if (repo.count() > 0) return; // already seeded
            repo.saveAll(List.of(
                // SCIENCE
                new Question("What is the chemical symbol for gold?",
                        "Au","Ag","Gd","Go","A","Science","EASY"),
                new Question("How many bones are in the adult human body?",
                        "206","208","212","200","A","Science","MEDIUM"),
                new Question("What planet is known as the Red Planet?",
                        "Mars","Jupiter","Venus","Saturn","A","Science","EASY"),
                new Question("What gas do plants primarily absorb for photosynthesis?",
                        "CO₂","O₂","N₂","H₂","A","Science","EASY"),
                new Question("What is the approximate speed of light?",
                        "299,792 km/s","150,000 km/s","400,000 km/s","200,000 km/s","A","Science","MEDIUM"),
                new Question("What particle has a negative electric charge?",
                        "Electron","Proton","Neutron","Positron","A","Science","EASY"),
                new Question("What is the powerhouse of the cell?",
                        "Mitochondria","Nucleus","Ribosome","Golgi body","A","Science","EASY"),

                // HISTORY
                new Question("In which year did World War II end?",
                        "1945","1944","1946","1943","A","History","EASY"),
                new Question("Who was the first person to walk on the Moon?",
                        "Neil Armstrong","Buzz Aldrin","Yuri Gagarin","Alan Shepard","A","History","EASY"),
                new Question("What year did the Berlin Wall fall?",
                        "1989","1991","1985","1987","A","History","MEDIUM"),
                new Question("Who painted the Mona Lisa?",
                        "Leonardo da Vinci","Michelangelo","Raphael","Botticelli","A","History","EASY"),
                new Question("Which ancient wonder stood in Alexandria?",
                        "The Lighthouse","The Colossus","Hanging Gardens","Statue of Zeus","A","History","MEDIUM"),

                // GEOGRAPHY
                new Question("What is the capital of Japan?",
                        "Tokyo","Beijing","Seoul","Bangkok","A","Geography","EASY"),
                new Question("Which is the world's largest ocean?",
                        "Pacific","Atlantic","Indian","Arctic","A","Geography","EASY"),
                new Question("What is the longest river in the world?",
                        "Nile","Amazon","Yangtze","Mississippi","A","Geography","MEDIUM"),
                new Question("How many continents are there on Earth?",
                        "7","6","5","8","A","Geography","EASY"),
                new Question("Which country has the most natural lakes?",
                        "Canada","Russia","USA","Finland","A","Geography","HARD"),

                // ENTERTAINMENT
                new Question("Who directed The Dark Knight (2008)?",
                        "Christopher Nolan","Tim Burton","Zack Snyder","J.J. Abrams","A","Entertainment","MEDIUM"),
                new Question("In which film does Captain Jack Sparrow appear?",
                        "Pirates of the Caribbean","Treasure Island","The Bounty","Blackbeard","A","Entertainment","EASY"),
                new Question("Which band performed 'Bohemian Rhapsody'?",
                        "Queen","The Beatles","Led Zeppelin","Pink Floyd","A","Entertainment","EASY"),
                new Question("What year was the first iPhone released?",
                        "2007","2005","2008","2010","A","Entertainment","MEDIUM"),
                new Question("What is the best-selling video game of all time?",
                        "Minecraft","Tetris","GTA V","Wii Sports","A","Entertainment","HARD"),

                // SPORTS
                new Question("How many players from each team are on the court in basketball?",
                        "5","6","7","4","A","Sports","EASY"),
                new Question("Which country won the FIFA World Cup in 2018?",
                        "France","Croatia","Brazil","Germany","A","Sports","MEDIUM"),
                new Question("How many rings are on the Olympic flag?",
                        "5","6","4","7","A","Sports","EASY"),
                new Question("Who holds the record for most Olympic gold medals?",
                        "Michael Phelps","Carl Lewis","Mark Spitz","Usain Bolt","A","Sports","MEDIUM"),
                new Question("What sport is played at Wimbledon?",
                        "Tennis","Cricket","Golf","Badminton","A","Sports","EASY")
            ));
        };
    }
}
