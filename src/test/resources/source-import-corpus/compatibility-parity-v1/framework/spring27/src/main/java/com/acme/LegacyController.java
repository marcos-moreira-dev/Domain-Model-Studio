package com.acme;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/legacy")
public class LegacyController { @GetMapping("/{id}") public Object find() { return null; } }
