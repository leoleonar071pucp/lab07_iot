package pe.edu.pucp.validadorservice.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ValidadorController {

    @GetMapping("/validar/alumno/{codigo}")
    public boolean validarAlumno(@PathVariable String codigo) {
        if (codigo == null || codigo.length() != 8) {
            return false;
        }
        if (!codigo.startsWith("20")) {
            return false;
        }
        // Verificar que todos sean digitos
        return codigo.matches("\\d{8}");
    }

    @GetMapping("/validar/candado/{pin}")
    public boolean validarCandado(@PathVariable String pin) {
        if (pin == null || pin.length() != 4) {
            return false;
        }
        if (!pin.matches("\\d{4}")) {
            return false;
        }
        
        // No números repetidos consecutivos
        for (int i = 0; i < pin.length() - 1; i++) {
            if (pin.charAt(i) == pin.charAt(i + 1)) {
                return false;
            }
        }
        return true;
    }
}
