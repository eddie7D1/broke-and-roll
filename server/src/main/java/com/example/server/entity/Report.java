package com.example.server.entity;

import com.example.server.entity.enums.PersonaType;
import jakarta.persistence.*;

@Entity
public class Report {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional=false)
    private GameSession session;

    @Enumerated(EnumType.STRING)
    @Column(nullable=false, length=20)
    private PersonaType personaType;

    @Column(length=4000)
    private String summaryText;

    public Report() { }

    public Report(GameSession session, PersonaType personaType, String summaryText) {
        this.session = session;
        this.personaType = personaType;
        this.summaryText = summaryText;
    }

    public Long getId() { return id; }
    public GameSession getSession() { return session; }
    public PersonaType getPersonaType() { return personaType; }
    public String getSummaryText() { return summaryText; }

    public void setId(Long id) { this.id = id; }
    public void setSession(GameSession session) { this.session = session; }
    public void setPersonaType(PersonaType personaType) { this.personaType = personaType; }
    public void setSummaryText(String summaryText) { this.summaryText = summaryText; }
}
