package com.esms.finance;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record InvoiceCreateRequest(

        LocalDate dueDate,

        @Size(max = 1000)
        String notes

) {
}