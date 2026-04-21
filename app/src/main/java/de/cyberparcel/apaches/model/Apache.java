package de.cyberparcel.apaches.model;

import java.util.List;

//AS: Wszytkie uwagi dotyczące modelu, odnoszą sięteż do Dto.
//Dlaczego istnieją Dto oraz model, skoro model nie jest wcale używany?
public record Apache(
    String id,
    String location,
    //AS: obie flagi lepiej zamienić na enumy, nawet jeśli mają tylko dwie wartości.
    //Zwiększa to bezpieczeństwo typów, i umożliwia rozszerzenie w przyszłości,
    //np accessibility może być podzielone na "bottom" oraz "top".
    boolean isAccessible, 
    boolean isRoundTheClock,
    List<WorkingHours> workingHours,
    List<Locker> lockers
) {
}