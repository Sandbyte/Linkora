package com.linkora.model;

public class Tag {

    private int id;
    private String name;
    private String color; // hex-цвет для отображения, например "#FF5733"

    public Tag() {}

    public Tag(String name, String color) {
        this.name = name;
        this.color = color;
    }

    public Tag(String name) {
        this.name = name;
        this.color = "#888888";
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    @Override
    public String toString() {
        return name;
    }
}
