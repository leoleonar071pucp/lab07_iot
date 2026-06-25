package pe.edu.pucp.orquestadorservice.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import pe.edu.pucp.orquestadorservice.client.ValidadorClient;
import pe.edu.pucp.orquestadorservice.model.SolicitudDesbloqueo;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@CrossOrigin(origins = "*")
public class OrquestadorController {

    @Autowired
    private ValidadorClient validadorClient;

    @PostMapping("/bici/solicitar-desbloqueo")
    public ResponseEntity<Map<String, Object>> solicitarDesbloqueo(
            @RequestBody SolicitudDesbloqueo solicitud) {

        Map<String, Object> respuesta = new HashMap<>();

        // 1. Validar código de alumno
        boolean alumnoValido;
        try {
            RestTemplate restTemplate = new RestTemplate();
            String validadorUrl = "http://localhost:8001/validar/alumno/" + solicitud.getCodigo();
            Boolean res = restTemplate.getForObject(validadorUrl, Boolean.class);
            alumnoValido = res != null && res;
        } catch (Exception e) {
            respuesta.put("error", "Error al conectar con el servicio validador (Alumno)");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(respuesta);
        }

        if (!alumnoValido) {
            respuesta.put("error", "El código de alumno no existe o es inválido");
            return ResponseEntity.badRequest().body(respuesta);
        }

        // 2. Validar PIN del candado
        boolean pinValido;
        try {
            pinValido = validadorClient.validarCandado(solicitud.getPin());
        } catch (Exception e) {
            respuesta.put("error", "Error al conectar con el servicio validador");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(respuesta);
        }

        if (!pinValido) {
            respuesta.put("error", "El PIN del candado IoT es inválido");
            return ResponseEntity.badRequest().body(respuesta);
        }

        // 3. Ambos válidos → generar token y timestamp
        String iotAuthToken = UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        long timestampAprobacion = Instant.now().toEpochMilli();

        respuesta.put("iot_auth_token", iotAuthToken);
        respuesta.put("timestamp_aprobacion", timestampAprobacion);
        respuesta.put("codigo", solicitud.getCodigo());
        respuesta.put("mensaje", "Desbloqueo aprobado. Retire la unidad en los próximos 120 segundos.");

        return ResponseEntity.ok(respuesta);
    }
}
