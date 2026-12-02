package com.company.vzvod.service.dto.raport;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class ShiftResultsRaportDto {
    private PersonDto recipient;
    private String shiftDate;
    private List<ShiftResultRouteDto> routes;
}
