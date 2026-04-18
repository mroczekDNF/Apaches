package de.cyberparcel.apaches.model;

public record Locker(
    String apacheId, 
    int index,
    //AS: nie trzeba tutaj używać float - wystarczy int, i rozmiar w cm albo mm.
    //Co do rozmiaru - nazwa zmiennej powinna zawierać jednostkę, (np widthMillimeters albo widthMm).
    float width, 
    float height, 
    float depth,
    //AS: podobnie jak w Apache - zamienić na enum. Czy jest tutaj potrzebne, skoro jest w "Apache"? A może tam jest niepotrzebne to pole?
    boolean isAccessible, 
    String packageId
) {
}
