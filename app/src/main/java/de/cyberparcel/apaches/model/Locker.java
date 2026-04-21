package de.cyberparcel.apaches.model;

public record Locker(
    String apacheId, 
    int index,
    //AS: nie trzeba tutaj używać float - wystarczy int, i rozmiar w cm albo mm.
    //Co do rozmiaru - nazwa zmiennej powinna zawierać jednostkę, (np widthMillimeters albo widthMm).
    int widthMm, 
    int heightMm, 
    int depthMm,
    //AS: podobnie jak w Apache - zamienić na enum. Czy jest tutaj potrzebne, skoro jest w "Apache"? A może tam jest niepotrzebne to pole?
    //MM: isAccessible w apachu odnosi sie do apacha a w lockerze do lockera.
    boolean isAccessible, 
    String packageId
) {
}
