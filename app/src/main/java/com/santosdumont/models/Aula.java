package com.santosdumont.models;

public class Aula {
    private final String horario;
    private String disciplina;
    private String professor;
    private String sala;
    private boolean semAula;
    private boolean textoLivre;

    public Aula(String horario, String disciplina, String professor) {
        this(horario, disciplina, professor, "");
    }

    public Aula(String horario, String disciplina, String professor, String sala) {
        this.horario = horario;
        this.disciplina = disciplina;
        this.professor = professor;
        this.sala = sala;
        this.semAula = false;
        this.textoLivre = false;
    }

    public Aula(String horario, String disciplina, String professor,
                String sala, boolean semAula, boolean textoLivre) {
        this.horario = horario;
        this.disciplina = disciplina;
        this.professor = professor;
        this.sala = sala;
        this.semAula = semAula;
        this.textoLivre = textoLivre;
    }

    public String getHorario() { return horario == null ? "" : horario; }
    public String getDisciplina() { return disciplina == null ? "" : disciplina; }
    public String getProfessor() { return professor == null ? "" : professor; }
    public String getSala() { return sala == null ? "" : sala; }
    public boolean isSemAula() { return semAula; }
    public boolean isTextoLivre() { return textoLivre; }

    public void setDisciplina(String d) { this.disciplina = d; }
    public void setProfessor(String p) { this.professor = p; }
    public void setSala(String s) { this.sala = s; }
    public void setSemAula(boolean s) { this.semAula = s; }
    public void setTextoLivre(boolean t) { this.textoLivre = t; }

    // D1: cor da barra do professor (0 = padrao)
    public int corBarra = 0;

    // ID da aula (mesmo professor + mesma materia = mesmo ID)
    public String aulaId() {
        String d = getDisciplina() == null ? "" : getDisciplina().trim().toUpperCase(java.util.Locale.ROOT);
        String p = getProfessor() == null ? "" : getProfessor().trim();
        return (d + "|" + p).hashCode() + "";
    }
}