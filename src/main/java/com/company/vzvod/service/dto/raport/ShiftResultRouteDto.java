package com.company.vzvod.service.dto.raport;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ShiftResultRouteDto {
    private String numberOfShift;
    private int countAdministrativeViolations;

    @JsonProperty("count_18_8")
    private int count188;

    @JsonProperty("count_19_3")
    private int count193;

    @JsonProperty("count_20_1")
    private int count201;

    @JsonProperty("count_20_20")
    private int count2020;

    @JsonProperty("count_20_21")
    private int count2021;

    @JsonProperty("count_20_25")
    private int count2025;

    private int countIbdr;

    /** Имя как в шаблоне: Crimital, не Criminal. */
    private int countCrimitalViolations;

    private int countOfStatements;
    private PersonDto employee;
}
