package com.tijara360.store.exception;
import com.tijara360.store.service.NotFoundException;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.*;
@RestControllerAdvice
public class ApiExceptionHandler {
 @ExceptionHandler(NotFoundException.class) @ResponseStatus(HttpStatus.NOT_FOUND)
 public Map<String,Object> notFound(NotFoundException e){return body(404,e.getMessage());}
 @ExceptionHandler(IllegalArgumentException.class) @ResponseStatus(HttpStatus.BAD_REQUEST)
 public Map<String,Object> badRequest(Exception e){return body(400,e.getMessage());}
 @ExceptionHandler(MethodArgumentNotValidException.class) @ResponseStatus(HttpStatus.BAD_REQUEST)
 public Map<String,Object> validation(MethodArgumentNotValidException e){
  Map<String,String> errors=new LinkedHashMap<>();
  e.getBindingResult().getFieldErrors().forEach(x->errors.put(x.getField(),x.getDefaultMessage()));
  Map<String,Object> b=body(400,"Données invalides");b.put("errors",errors);return b;
 }
 private Map<String,Object> body(int status,String message){
  Map<String,Object> m=new LinkedHashMap<>();m.put("timestamp",Instant.now());m.put("status",status);m.put("error",message);return m;
 }
}
