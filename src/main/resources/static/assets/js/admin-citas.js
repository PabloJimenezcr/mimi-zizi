(() => {
    'use strict';

    // MODAL PARA GESTIONAR LA CITA
    const modal = document.getElementById('gestionarCitaModal');

    if (modal) {

        const form = document.getElementById('gestionarCitaForm');

        const mascota = document.getElementById('modalCitaMascota');
        const contexto = document.getElementById('modalCitaContexto');

        const estado = document.getElementById('modalEstado');
        const observaciones = document.getElementById('modalObservaciones');

        const foto = document.getElementById('modalCitaFoto');
        const fotoFallback = document.getElementById('modalCitaFotoFallback');

        modal.addEventListener('show.bs.modal', (event) => {

            const boton = event.relatedTarget;

            if (!boton) return;

            const id = boton.dataset.citaId;

            if (!id) return;

            const plantilla = form.dataset.actionTemplate;

            form.action = plantilla.replace(
                '/0/estado',
                `/${encodeURIComponent(id)}/estado`
            );

            mascota.textContent = boton.dataset.citaMascota || 'Mascota';

            contexto.textContent = [
                boton.dataset.citaCliente,
                boton.dataset.citaCorreo,
                boton.dataset.citaFecha,
                boton.dataset.citaHorario
            ].filter(Boolean).join(' · ');

            estado.value = boton.dataset.citaEstado || 'PENDIENTE';

            observaciones.value = boton.dataset.citaObservaciones || '';

            if (foto && fotoFallback) {

                foto.hidden = true;
                foto.removeAttribute('src');

                foto.alt = `Fotografía de ${mascota.textContent}`;

                fotoFallback.hidden = false;

                const tieneFoto = boton.dataset.citaTieneFoto === 'true';
                const rutaFoto = boton.dataset.citaFoto;

                if (tieneFoto && rutaFoto) {

                    foto.onload = () => {
                        foto.hidden = false;
                        fotoFallback.hidden = true;
                    };

                    foto.onerror = () => {
                        foto.hidden = true;
                        fotoFallback.hidden = false;
                    };

                    foto.src = rutaFoto;
                }
            }
        });
    }

    // MODAL PARA CONSULTAR SERVICIOS
    const serviciosModal = document.getElementById('serviciosCitaModal');

    if (!serviciosModal) return;

    const serviciosMascota = document.getElementById('serviciosCitaMascota');
    const serviciosContexto = document.getElementById('serviciosCitaContexto');

    const loading = document.getElementById('serviciosCitaLoading');
    const error = document.getElementById('serviciosCitaError');
    const empty = document.getElementById('serviciosCitaEmpty');
    const list = document.getElementById('serviciosCitaList');

    const totalContainer = document.getElementById('serviciosCitaTotal');
    const totalValue = document.getElementById('serviciosCitaTotalValor');

    const formatoMoneda = new Intl.NumberFormat('es-CR', {
        style: 'currency',
        currency: 'CRC',
        minimumFractionDigits: 2
    });

    let solicitudActual = null;

    function crearElemento(tag, className, contenido) {

        const elemento = document.createElement(tag);

        if (className) {
            elemento.className = className;
        }

        if (contenido !== undefined) {
            elemento.textContent = contenido;
        }

        return elemento;
    }

    function limpiarServicios() {

        list.replaceChildren();

        error.hidden = true;
        error.textContent = '';

        empty.hidden = true;
        totalContainer.hidden = true;

        totalValue.textContent = formatoMoneda.format(0);
    }

    function mostrarServicio(servicio) {

        const card = crearElemento('article', 'admin-cita-service-item');

        const information = crearElemento(
            'div',
            'admin-cita-service-info'
        );

        const title = crearElemento(
            'strong',
            '',
            servicio.nombreServicio || 'Servicio'
        );

        const description = crearElemento(
            'p',
            '',
            servicio.descripcionServicio || 'Sin descripción disponible.'
        );

        const duration = crearElemento(
            'small',
            '',
            servicio.duracionMinutos != null
                ? `${servicio.duracionMinutos} minutos`
                : 'Duración no disponible'
        );

        const price = crearElementPlaceholder(
            formatoMoneda.format(Number(servicio.precioAplicado))
        );

        information.append(title, description, duration);

        card.append(information, price);

        return card;
    }

    function crearElementPlaceholder(texto) {
        return crearElemento(
            'strong',
            'admin-cita-service-price',
            texto
        );
    }

    async function cargarServicios(url) {

        if (solicitudActual) {
            solicitudActual.abort();
        }

        solicitudActual = new AbortController();

        try {

            const response = await fetch(url, {
                method: 'GET',
                headers: {
                    'Accept': 'application/json'
                },
                signal: solicitudActual.signal
            });

            if (!response.ok) {
                throw new Error('No se pudieron consultar los servicios.');
            }

            const servicios = await response.json();

            loading.hidden = true;

            if (!Array.isArray(servicios) || servicios.length === 0) {
                empty.hidden = false;
                return;
            }

            let total = 0;

            servicios.forEach((servicio) => {

                const precio = Number(servicio.precioAplicado);

                if (!Number.isFinite(precio) || precio < 0) {
                    throw new Error('Se encontró un precio no válido.');
                }

                total += precio;

                list.appendChild(mostrarServicio(servicio));
            });

            totalValue.textContent = formatoMoneda.format(total);

            totalContainer.hidden = false;

        } catch (exception) {

            if (exception.name === 'AbortError') return;

            loading.hidden = true;
            error.textContent = exception.message;
            error.hidden = false;
        }
    }

    serviciosModal.addEventListener('show.bs.modal', (event) => {

        const boton = event.relatedTarget;

        if (!boton) return;

        limpiarServicios();

        loading.hidden = false;

        serviciosMascota.textContent =
            boton.dataset.citaMascota || 'Mascota';

        serviciosContexto.textContent = [
            boton.dataset.citaCliente,
            boton.dataset.citaFecha
        ].filter(Boolean).join(' · ');

        const url = boton.dataset.serviciosUrl;

        if (!url) {
            loading.hidden = true;
            error.textContent = 'No se encontró la dirección de consulta.';
            error.hidden = false;
            return;
        }

        cargarServicios(url);
    });

    serviciosModal.addEventListener('hidden.bs.modal', () => {

        if (solicitudActual) {
            solicitudActual.abort();
            solicitudActual = null;
        }

        limpiarServicios();
        loading.hidden = true;
    });

})();