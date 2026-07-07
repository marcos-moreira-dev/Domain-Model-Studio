# Tanda 034 — Inferencia de relaciones Python basada en evidencia

## Regla central

Las relaciones Python se generan a partir de evidencia explícita del AST y del typing. Los nombres similares no crean conectores normales.

Evidencias principales:

- herencia declarada;
- atributos tipados;
- parámetros tipados de constructor;
- parámetros y retornos de métodos;
- referencias dentro de type aliases.

Las relaciones conservan estado, confianza, evidencia, multiplicidad y política de visualización conforme al contrato transversal 025–028.
