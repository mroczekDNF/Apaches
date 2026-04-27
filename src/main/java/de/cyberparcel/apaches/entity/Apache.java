package de.cyberparcel.apaches.entity;

import java.util.List;

//AS: Wszytkie uwagi dotyczące modelu, odnoszą sięteż do Dto.
//Dlaczego istnieją Dto oraz model, skoro model nie jest wcale używany?
//IL: będzie używane w przyszłości :3
public record Apache(
    String id,
    String location,
    Accessibility accessibility, 
    WorkingHoursModel workingHoursModel,
    List<WorkingHours> workingHours,
    List<Locker> lockers
) {
}