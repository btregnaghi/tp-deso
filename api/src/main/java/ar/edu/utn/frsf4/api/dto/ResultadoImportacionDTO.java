package ar.edu.utn.frsf4.api.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResultadoImportacionDTO {

    private int creados;
    private int actualizados;
    private int eliminados;
    private int totalProcesados;
}
