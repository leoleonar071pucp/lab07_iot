package pe.edu.pucp.bicipucp.network;

/**
 * Configuración centralizada de la URL del backend Spring Boot.
 * IMPORTANTE: Cambia esta IP por la IP local de la computadora donde
 * corre el orquestador-service (el que pide el profesor).
 *
 * Para obtener tu IP en Windows: abre CMD y escribe "ipconfig"
 * Busca la "Dirección IPv4" de tu adaptador de red (ej: 192.168.1.15)
 *
 * Ejemplo: BASE_URL = "http://192.168.1.15:8080";
 */
public class AppConfig {
    // ⚠️ CAMBIAR ESTA IP POR LA IP LOCAL DEL SERVIDOR DEL PROFESOR ⚠️
    public static final String BASE_URL = "http://192.168.0.244:8080";
    public static final String ENDPOINT_DESBLOQUEO = BASE_URL + "/bici/solicitar-desbloqueo";

    // Firestore Collection
    public static final String COLLECTION_USUARIOS = "usuarios";

    // Supabase
    public static final String SUPABASE_URL = "https://exihntkanqttilwhehmo.supabase.co";
    public static final String SUPABASE_KEY = "sb_publishable_OurZeoe-lhMkMyby7cH5gQ_fPAqnSy6";
}
