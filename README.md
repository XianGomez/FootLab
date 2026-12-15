# FootLab

## 1. Descripción del proyecto

**FootLab** es una aplicación diseñada para ayudar a los entrenadores y clubes de fútbol a crear, gestionar y adaptar tareas de entrenamiento, además de realizar un seguimiento de la condición física y anímica de los jugadores.

Su objetivo es facilitar la planificación de los entrenamientos y permitir que estos se adapten a las necesidades de cada futbolista.

## 2. Tecnologías y dependencias

El backend del proyecto estará desarrollado utilizando **Spring Boot**, junto con las siguientes dependencias:

| Dependencia | Descripción |
|---|---|
| Spring Data JPA | Permite gestionar la persistencia de datos y la comunicación con la base de datos mediante entidades y repositorios. |
| Spring Boot DevTools | Facilita el desarrollo mediante herramientas de reinicio automático cuando se realizan cambios en el código. |
| Spring Web | Permite desarrollar la API REST para conectar el backend con el frontend. |
| PDF Document Reader | Permite leer y extraer información de documentos PDF para facilitar la importación y gestión de tareas de entrenamiento. |

### Dependencias principales

- `spring-boot-starter-data-jpa`
- `spring-boot-devtools`
- `spring-boot-starter-web`
- `spring-ai-pdf-document-reader`

## 3. Funcionalidades principales

### Para el entrenador

- Crear tareas de entrenamiento antes de las sesiones, teniendo en cuenta el estado de los jugadores.
- Importar tareas desde documentos PDF.
- Importar tareas desde un workshop.
- Crear tareas adaptadas mediante filtros.
- Consultar la dificultad de las tareas creadas en función de los filtros seleccionados.
- Consultar el estado físico y anímico de los jugadores.
- Adaptar las tareas según las necesidades y el estado de los futbolistas.

### Para los jugadores

- Registrar su estado antes y después de cada entrenamiento.
- Utilizar la escala de Borg para indicar su percepción del esfuerzo.
- Comunicar cómo se encuentran físicamente y anímicamente.

### Para el club

- Consultar las tareas creadas por el entrenador.
- Tener acceso a la planificación de los entrenamientos.

## 4. Sistema de seguimiento

La aplicación permitirá realizar un seguimiento individualizado de cada jugador:

1. El jugador registra su estado antes del entrenamiento.
2. El jugador vuelve a registrar su estado después de entrenar.
3. Se utiliza la escala de Borg para valorar el esfuerzo percibido.
4. El entrenador consulta los resultados.
5. El entrenador adapta las tareas según la información obtenida.

## 5. Adaptación de los entrenamientos

Una de las ideas principales de FootLab es que el entrenador pueda crear tareas teniendo en cuenta diferentes factores:

- Estado físico de los jugadores.
- Estado anímico.
- Dificultad de las tareas.
- Necesidades individuales de los futbolistas.

La aplicación también permitirá utilizar filtros para facilitar la creación y selección de ejercicios.

## 6. Objetivo principal

Conseguir que los entrenamientos sean más personalizados, permitiendo al entrenador conocer mejor a sus jugadores y adaptar las sesiones a sus capacidades y necesidades.

## 7. Resumen de la propuesta de valor

FootLab reúne tres aspectos fundamentales:

- **Planificación:** creación, importación y gestión de tareas.
- **Seguimiento:** control del estado físico y anímico de los jugadores.
- **Personalización:** adaptación de los entrenamientos según las necesidades individuales.

## 8. Idea principal del proyecto

**FootLab quiere conectar el trabajo del entrenador con el estado real de sus jugadores para conseguir entrenamientos más inteligentes, personalizados y eficientes.****