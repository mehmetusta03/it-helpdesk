package com.ithelpdesk.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Global exception handler — catches unhandled exceptions and
 * redirects with a user-friendly error message instead of leaking
 * stack traces.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(InvalidTransitionException.class)
    public String handleInvalidTransition(InvalidTransitionException ex,
                                           RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error", ex.getMessage());
        return "redirect:/dashboard";
    }

    @ExceptionHandler(UnauthorizedActionException.class)
    public String handleUnauthorized(UnauthorizedActionException ex,
                                      RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error", "Yetkiniz yok: " + ex.getMessage());
        return "redirect:/dashboard";
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public String handleBadRequest(IllegalArgumentException ex,
                                    RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error", ex.getMessage());
        return "redirect:/dashboard";
    }

    /** Var olmayan endpoint'ler için 404 döndür — redirect yapma. */
    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<String> handleNotFound(Exception ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Sayfa bulunamadı");
    }

    @ExceptionHandler(Exception.class)
    public String handleGeneric(Exception ex, RedirectAttributes redirectAttributes) {
        log.error("Beklenmeyen hata oluştu", ex);
        redirectAttributes.addFlashAttribute("error",
                "Beklenmeyen bir hata oluştu. Lütfen tekrar deneyin.");
        return "redirect:/dashboard";
    }
}
