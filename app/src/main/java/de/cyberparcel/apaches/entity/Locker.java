package de.cyberparcel.apaches.entity;

public record Locker(
    String apacheId, 
    int index,
    int widthMm, 
    int heightMm, 
    int depthMm,
    //AS: podobnie jak w Apache - zamienić na enum. Czy jest tutaj potrzebne, skoro jest w "Apache"? A może tam jest niepotrzebne to pole?
    //MM: isAccessible w apachu odnosi sie do apacha a w lockerze do lockera.
    //IL: w nowej wersji apacze oraz lockery będą miały accessibility bo tak jest lepiej.
    Accessibility accessibility, 
    String packageId
) {
}
