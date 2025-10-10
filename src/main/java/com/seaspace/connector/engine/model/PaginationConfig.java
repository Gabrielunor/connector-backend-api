package com.seaspace.connector.engine.model;

public class PaginationConfig {
    private String type;         // link, offset, cursor, none
    private String nextPath;     // JsonPath
    private boolean absolute;    // se o nextPageUrl é absoluto

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getNextPath() { return nextPath; }
    public void setNextPath(String nextPath) { this.nextPath = nextPath; }

    public boolean isAbsolute() { return absolute; }
    public void setAbsolute(boolean absolute) { this.absolute = absolute; }
}
