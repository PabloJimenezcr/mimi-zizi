(() => {
    'use strict';

    const forms = document.querySelectorAll('.schedule-state-form');

    forms.forEach((form) => {

        form.addEventListener('submit', async (event) => {

            event.preventDefault();

            const fecha = form.dataset.scheduleDate || '';
            const horario = form.dataset.scheduleTime || '';
            const action = form.dataset.actionLabel || 'modificar';

            let confirmed = false;

            if (window.Swal) {

                const result = await Swal.fire({

                    title: action === 'bloquear'
                        ? '¿Bloquear este horario?'
                        : '¿Habilitar este horario?',

                    html: `
                        <p>Estás a punto de <strong>${action}</strong> este bloque:</p>
                        <strong>${fecha}</strong>
                        <br>
                        <span>${horario}</span>
                    `,

                    icon: 'question',

                    showCancelButton: true,

                    confirmButtonText: action === 'bloquear'
                        ? 'Sí, bloquear'
                        : 'Sí, habilitar',

                    cancelButtonText: 'Cancelar',

                    reverseButtons: true,

                    focusCancel: true,

                    confirmButtonColor: '#ff4f8b',

                    cancelButtonColor: '#647681'
                });

                confirmed = result.isConfirmed;

            } else {

                confirmed = window.confirm(
                    `¿Deseas ${action} el horario ${fecha}, ${horario}?`
                );

            }

            if (confirmed) {
                form.submit();
            }

        });

    });


    // CONFIRMAR ELIMINACIÓN DE HORARIO
    const deleteForms = document.querySelectorAll('.schedule-delete-form');

    deleteForms.forEach((form) => {

        form.addEventListener('submit', async (event) => {

            event.preventDefault();

            const fecha = form.dataset.scheduleDate || '';
            const horario = form.dataset.scheduleTime || '';

            let confirmed = false;

            if (window.Swal) {

                const result = await Swal.fire({

                    title: '¿Eliminar este horario?',

                    text: `Horario del ${fecha}, de ${horario}. Si tiene citas asociadas, se bloqueará en lugar de eliminarse para conservar el historial.`,

                    icon: 'warning',

                    showCancelButton: true,

                    confirmButtonText: 'Sí, continuar',

                    cancelButtonText: 'No, cancelar',

                    reverseButtons: true,

                    focusCancel: true,

                    confirmButtonColor: '#dc3545',

                    cancelButtonColor: '#647681'

                });

                confirmed = result.isConfirmed;

            } else {

                confirmed = window.confirm(
                    `¿Deseas eliminar el horario del ${fecha}, de ${horario}? Si tiene citas asociadas, será bloqueado.`
                );

            }

            if (confirmed) {
                form.submit();
            }

        });

    });

})();