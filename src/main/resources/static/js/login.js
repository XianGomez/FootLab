const botonesRol = document.querySelectorAll('.btn-rol');
const inputRol = document.getElementById('rol');

botonesRol.forEach((boton) => {
    boton.addEventListener('click', () => {
        botonesRol.forEach((b) => b.classList.remove('activo'));
        boton.classList.add('activo');
        inputRol.value = boton.dataset.rol;
    });
});