(() => {
    'use strict';

    // CONFIRMAR ACTIVAR O DESACTIVAR
    const stateForms = document.querySelectorAll('.service-state-form');

    stateForms.forEach((form) => {

        form.addEventListener('submit', async (event) => {

            event.preventDefault();

            const serviceName = form.dataset.serviceName || 'este servicio';
            const action = form.dataset.actionLabel || 'modificar';

            let confirmed = false;

            if (window.Swal) {

                const result = await Swal.fire({
                    title: action === 'desactivar'
                        ? '¿Desactivar este servicio?'
                        : '¿Activar este servicio?',

                    text: `Estás a punto de ${action} el servicio: ${serviceName}`,

                    icon: 'question',
                    showCancelButton: true,
                    confirmButtonText: action === 'desactivar'
                        ? 'Sí, desactivar'
                        : 'Sí, activar',
                    cancelButtonText: 'Cancelar',
                    reverseButtons: true,
                    focusCancel: true,
                    confirmButtonColor: '#ff4f8b',
                    cancelButtonColor: '#647681'
                });

                confirmed = result.isConfirmed;

            } else {

                confirmed = window.confirm(
                    `¿Deseas ${action} el servicio "${serviceName}"?`
                );

            }

            if (confirmed) {
                form.submit();
            }

        });

    });


    // CONFIRMAR ELIMINACIÓN
    const deleteForms = document.querySelectorAll('.service-delete-form');

    deleteForms.forEach((form) => {

        form.addEventListener('submit', async (event) => {

            event.preventDefault();

            const serviceName = form.dataset.serviceName || 'este servicio';

            let confirmed = false;

            if (window.Swal) {

                const result = await Swal.fire({

                    title: '¿Eliminar este servicio?',

                    text: `Vas a retirar "${serviceName}" del catálogo. Si tiene citas anteriores, se conservará su historial y solo se desactivará.`,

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
                    `¿Deseas eliminar "${serviceName}" del catálogo? Si tiene citas anteriores, se conservará su historial.`
                );

            }

            if (confirmed) {
                form.submit();
            }

        });

    });

})();