package ar.edu.utn.frsf4.api.service;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import ar.edu.utn.frsf4.api.event.CuestionarioCompletadoEvent;
import ar.edu.utn.frsf4.api.model.Competencia;
import ar.edu.utn.frsf4.api.model.Cuestionario;
import ar.edu.utn.frsf4.api.model.Factor;
import ar.edu.utn.frsf4.api.model.ItemPregunta;
import ar.edu.utn.frsf4.api.model.PuntajeCompetencia;
import ar.edu.utn.frsf4.api.model.PuntajeFactor;
import ar.edu.utn.frsf4.api.repository.CuestionarioRepository;

@Service
public class PuntajeAsyncService {

    private final CuestionarioRepository cuestionarioRepository;

    public PuntajeAsyncService(CuestionarioRepository cuestionarioRepository){
        this.cuestionarioRepository = cuestionarioRepository;
    }
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void calcularPuntajesAsync(CuestionarioCompletadoEvent evento) {
        calcularPuntajeSincrono(evento.idCuestionario());
    }

    private void calcularPuntajeSincrono(Long idCuestionario){
        Cuestionario cuestionario = cuestionarioRepository.findById(idCuestionario)
                     .orElseThrow(() -> new NoSuchElementException("No existe un cuestionario con ese ID"));

        //Juntamos todos los itemsPregunta de todos los bloques
        List<ItemPregunta> items = cuestionario.getBloques().stream()
                        .flatMap(bloque -> bloque.getItemsPregunta().stream())
                        .toList();
        
        //Agrupa,mos los items por competencia y adentro por factor
        Map<Competencia, Map<Factor, List<ItemPregunta>>> agrupados = items.stream()
                .collect(Collectors.groupingBy(
                item -> item.getPregunta().getFactor().getCompetencia(),
                Collectors.groupingBy(item -> item.getPregunta().getFactor())));
        

        double sumaCompetencias = 0; 
        //Recorremos todas las competencias con sus factores y calculamos
        for (Map.Entry<Competencia, Map<Factor, List<ItemPregunta>>> entradaCompetencia : agrupados.entrySet()) {
            Competencia competencia = entradaCompetencia.getKey();
            Map<Factor, List<ItemPregunta>> factores = entradaCompetencia.getValue();

            PuntajeCompetencia puntajeCompetencia = new PuntajeCompetencia(competencia);
            double sumaFactores = 0;

            for (Map.Entry<Factor, List<ItemPregunta>> entradaFactor : factores.entrySet()) {
                Factor factor = entradaFactor.getKey();
                List<ItemPregunta> itemsDelFactor = entradaFactor.getValue();

                //Puntaje de una pregunta
                double suma = itemsDelFactor.stream()
                    .mapToDouble(ItemPregunta::calcularPuntajeObtenido)
                    .sum();
                
                //puntaje de todo el factor
                double puntajeFactor = suma / itemsDelFactor.size();

                //agregamos a la competncia su puntaje del factor
                puntajeCompetencia.agregarPuntajeFactor(new PuntajeFactor(factor, puntajeFactor));
                sumaFactores += puntajeFactor;
            }

            double promedioCompetencia = sumaFactores / factores.size();

            //seteamos el promedio de la competencia y lo sumamos a la suma de las competencias
            puntajeCompetencia.setPuntaje(promedioCompetencia);
            cuestionario.agregarPuntajeCompetencia(puntajeCompetencia);
            sumaCompetencias += promedioCompetencia;
        }

        //seteamos el puntaje final y guardamos
        cuestionario.setPuntajeTotal(sumaCompetencias / agrupados.size());                
        cuestionarioRepository.save(cuestionario);
    }
}
