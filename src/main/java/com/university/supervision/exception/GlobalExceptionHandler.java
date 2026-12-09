package com.university.supervision.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public Object handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
        }
        ModelAndView mav = new ModelAndView("error/error");
        mav.setStatus(HttpStatus.NOT_FOUND);
        mav.addObject("statusCode", 404);
        mav.addObject("errorTitle", "Record Not Found");
        mav.addObject("errorMessage", ex.getMessage());
        return mav;
    }

    @ExceptionHandler({UnauthorizedAccessException.class, AccessDeniedException.class})
    public Object handleForbidden(Exception ex, HttpServletRequest request) {
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", ex.getMessage()));
        }
        ModelAndView mav = new ModelAndView("error/error");
        mav.setStatus(HttpStatus.FORBIDDEN);
        mav.addObject("statusCode", 403);
        mav.addObject("errorTitle", "Access Denied");
        mav.addObject("errorMessage", ex.getMessage() != null ? ex.getMessage() : "You do not have permission to access this resource.");
        return mav;
    }

    @ExceptionHandler({BusinessException.class, ConflictException.class})
    public Object handleBusinessError(RuntimeException ex, HttpServletRequest request, RedirectAttributes redirectAttributes) {
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", ex.getMessage()));
        }
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isBlank() && !referer.contains("/error")) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:" + referer;
        }
        ModelAndView mav = new ModelAndView("error/error");
        mav.setStatus(HttpStatus.BAD_REQUEST);
        mav.addObject("statusCode", 400);
        mav.addObject("errorTitle", "Action Could Not Be Completed");
        mav.addObject("errorMessage", ex.getMessage());
        return mav;
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Object handleMaxUpload(MaxUploadSizeExceededException ex, HttpServletRequest request, RedirectAttributes redirectAttributes) {
        String msg = "Uploaded file exceeds the maximum allowed limit of 25 MB.";
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(Map.of("error", msg));
        }
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isBlank()) {
            redirectAttributes.addFlashAttribute("errorMessage", msg);
            return "redirect:" + referer;
        }
        ModelAndView mav = new ModelAndView("error/error");
        mav.setStatus(HttpStatus.PAYLOAD_TOO_LARGE);
        mav.addObject("statusCode", 413);
        mav.addObject("errorTitle", "File Too Large");
        mav.addObject("errorMessage", msg);
        return mav;
    }

    @ExceptionHandler(Exception.class)
    public Object handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception at {}: {}", request.getRequestURI(), ex.getMessage(), ex);
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "An unexpected server error occurred."));
        }
        ModelAndView mav = new ModelAndView("error/error");
        mav.setStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        mav.addObject("statusCode", 500);
        mav.addObject("errorTitle", "Unexpected Application Error");
        mav.addObject("errorMessage", "An unexpected condition occurred while processing your request.");
        return mav;
    }

    private boolean isApiRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String accept = request.getHeader("Accept");
        return uri.startsWith("/api/") || (accept != null && accept.contains("application/json"));
    }
}
