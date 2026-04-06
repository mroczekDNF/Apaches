package de.cyberparcel.apaches.model;

public class Apache {
    private String id;
    private int locationId;
    private boolean isAccessible;
    private boolean isRoundTheClock;
    
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public int getLocationId() {
        return locationId;
    }

    public void setLocationId(int locationId) {
        this.locationId = locationId;
    }

    public boolean isAccessible() {
        return isAccessible;
    }

    public void setAccessible(boolean accessible) {
        isAccessible = accessible;
    }

    public boolean isRoundTheClock() {
        return isRoundTheClock;
    }

    public void setRoundTheClock(boolean roundTheClock) {
        isRoundTheClock = roundTheClock;
    }
}