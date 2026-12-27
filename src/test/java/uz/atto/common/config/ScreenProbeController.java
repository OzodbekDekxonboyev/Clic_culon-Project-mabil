package uz.atto.common.config;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ScreenProbeController {
    @GetMapping("/screen-probe")
    public String screen() {
        return "ok";
    }
}