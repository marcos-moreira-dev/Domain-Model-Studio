# Tanda 063 — Layout UML de clases profesional

La geometría inicial de UML Clases se organiza con estas prioridades:

1. herencia e implementación definen la columna vertebral jerárquica;
2. package y módulo conservan proximidad visual;
3. asociaciones y dependencias secundarias no fuerzan una única subgráfica gigante;
4. cada subgráfica se empaqueta con cajas de tamaño real;
5. los módulos se distribuyen con ancho objetivo adaptativo para evitar lienzos patológicamente altos;
6. el routing ortogonal se ejecuta después de fijar la geometría;
7. la regeneración explícita conserva determinismo y el flujo normal sigue preservando posiciones manuales.

Las relaciones secundarias no se eliminan: continúan formando parte del documento y del routing; solo dejan de dominar la estratificación principal.
