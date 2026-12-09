document.addEventListener('DOMContentLoaded', () => {

    const form = document.getElementById('reservation-form');

    if (!form) {
        return;
    }

    const petInputs = form.querySelectorAll('input[name="mascotaId"]');
    const serviceInputs = form.querySelectorAll('.js-reservation-service');

    const summaryPet = document.getElementById('summary-pet');
    const summaryServices = document.getElementById('summary-services');
    const summaryCount = document.getElementById('summary-service-count');
    const summaryDuration = document.getElementById('summary-duration');
    const summaryTotal = document.getElementById('summary-total');

    const summaryPetImage = document.getElementById('summary-pet-image');
    const summaryPetFallback = document.getElementById('summary-pet-fallback');

    const pointsInput = document.getElementById('puntosAUtilizar');
    const summaryDiscount = document.getElementById('summary-discount');
    const pointsFeedback = document.getElementById('puntos-feedback');

    const feedback = document.getElementById('reservation-feedback');
    const submitButton = form.querySelector('.reservation-submit');

    const currencyFormatter = new Intl.NumberFormat('es-CR', {
        style: 'currency',
        currency: 'CRC',
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    });

    let puntosValidos = true;
    let subtotalActual = 0;

    function actualizarMascota() {

        const selectedPet = form.querySelector('input[name="mascotaId"]:checked');

        if (!selectedPet) {
            if (summaryPet) {
                summaryPet.textContent = 'Selecciona una mascota';
            }

            if (summaryPetImage) {
                summaryPetImage.hidden = true;
                summaryPetImage.removeAttribute('src');
            }

            if (summaryPetFallback) {
                summaryPetFallback.hidden = false;
            }

            return;
        }

        const petName = selectedPet.dataset.petName || 'Tu mascota';
        const petPhoto = selectedPet.dataset.petPhoto;
        const hasPhoto = selectedPet.dataset.petHasPhoto === 'true';

        if (summaryPet) {
            summaryPet.textContent = petName;
        }

        if (!summaryPetImage || !summaryPetFallback) {
            return;
        }

        if (hasPhoto && petPhoto) {
            summaryPetImage.alt = `Fotografía de ${petName}`;
            summaryPetImage.onerror = () => {
                summaryPetImage.hidden = true;
                summaryPetImage.removeAttribute('src');
                summaryPetFallback.hidden = false;
            };
            summaryPetImage.src = petPhoto;
            summaryPetImage.hidden = false;
            summaryPetFallback.hidden = true;
        } else {
            summaryPetImage.hidden = true;
            summaryPetImage.removeAttribute('src');
            summaryPetFallback.hidden = false;
        }
    }

    function actualizarDescuento(subtotal) {

        subtotalActual = Number.isFinite(subtotal) ? subtotal : 0;

        if (summaryTotal) {
            summaryTotal.textContent = currencyFormatter.format(subtotalActual);
        }

        // Si el cliente aún no tiene 50 puntos, el campo no se renderiza.
        if (!pointsInput || !summaryDiscount || !pointsFeedback) {
            puntosValidos = true;
            return;
        }

        const saldoDisponible = Number(pointsInput.dataset.balance || 0);
        const valorPunto = Number(pointsInput.dataset.pointValue || 50);
        const canjeMinimo = Number(pointsInput.dataset.minimum || 50);
        const porcentajeMaximo = Number(pointsInput.dataset.maxPercentage || 20) / 100;

        const rawValue = pointsInput.value.trim();
        const puntos = rawValue === '' ? 0 : Number(rawValue);

        const descuentoMaximo = subtotalActual * porcentajeMaximo;
        const puntosMaximosPorSubtotal = Math.floor(descuentoMaximo / valorPunto);
        const puntosMaximos = Math.min(saldoDisponible, puntosMaximosPorSubtotal);

        let descuento = 0;
        let mensaje = '';
        puntosValidos = true;

        if (!Number.isInteger(puntos) || puntos < 0) {
            puntosValidos = false;
            mensaje = 'Introduce una cantidad válida de puntos.';
        } else if (puntos > 0 && puntos < canjeMinimo) {
            puntosValidos = false;
            mensaje = `El canje mínimo es de ${canjeMinimo} puntos.`;
        } else if (puntos > saldoDisponible) {
            puntosValidos = false;
            mensaje = 'No tienes suficientes puntos disponibles.';
        } else if (puntos > 0 && puntosMaximos < canjeMinimo) {
            puntosValidos = false;
            mensaje = `El subtotal todavía no permite aplicar el canje mínimo. Selecciona servicios por al menos ${currencyFormatter.format((canjeMinimo * valorPunto) / porcentajeMaximo)}.`;
        } else if (puntos > puntosMaximos) {
            puntosValidos = false;
            mensaje = `Puedes utilizar hasta ${puntosMaximos} puntos en esta reserva (límite del 20%).`;
        } else if (puntos >= canjeMinimo) {
            descuento = puntos * valorPunto;
            mensaje = `¡Estás ahorrando ${currencyFormatter.format(descuento)}!`;
        } else if (saldoDisponible >= canjeMinimo && puntosMaximos >= canjeMinimo) {
            mensaje = `Puedes utilizar entre ${canjeMinimo} y ${puntosMaximos} puntos en esta reserva.`;
        } else if (saldoDisponible >= canjeMinimo) {
            mensaje = `Selecciona servicios por al menos ${currencyFormatter.format((canjeMinimo * valorPunto) / porcentajeMaximo)} para habilitar el canje.`;
        }

        summaryDiscount.textContent = currencyFormatter.format(descuento);

        if (summaryTotal) {
            summaryTotal.textContent = currencyFormatter.format(Math.max(0, subtotalActual - descuento));
        }

        pointsFeedback.textContent = mensaje;
        pointsInput.setAttribute('aria-invalid', String(!puntosValidos));
        pointsFeedback.classList.toggle('is-error', !puntosValidos);
        pointsFeedback.classList.toggle('is-success', puntosValidos && puntos >= canjeMinimo);
    }

    function actualizarServicios() {

        const selectedServices = Array.from(serviceInputs)
            .filter(input => input.checked);

        let total = 0;
        let duration = 0;

        if (summaryServices) {
            summaryServices.replaceChildren();
        }

        if (selectedServices.length === 0) {
            if (summaryServices) {
                const emptyItem = document.createElement('li');
                emptyItem.className = 'reservation-summary__empty-service';
                emptyItem.textContent = 'Aún no has seleccionado servicios.';
                summaryServices.appendChild(emptyItem);
            }
        } else {
            selectedServices.forEach(input => {
                const serviceName = input.dataset.serviceName || 'Servicio';
                const price = Number(input.dataset.price);
                const serviceDuration = Number(input.dataset.duration);

                total += Number.isFinite(price) ? price : 0;
                duration += Number.isFinite(serviceDuration) ? serviceDuration : 0;

                if (summaryServices) {
                    const item = document.createElement('li');
                    const name = document.createElement('span');
                    const amount = document.createElement('strong');

                    name.textContent = serviceName;
                    amount.textContent = currencyFormatter.format(Number.isFinite(price) ? price : 0);
                    item.append(name, amount);
                    summaryServices.appendChild(item);
                }
            });
        }

        if (summaryCount) {
            summaryCount.textContent = String(selectedServices.length);
        }

        if (summaryDuration) {
            summaryDuration.textContent = `${duration} min`;
        }

        actualizarDescuento(total);
    }

    // Eventos de mascota y servicios.
    petInputs.forEach(input => {
        input.addEventListener('change', actualizarMascota);
    });

    serviceInputs.forEach(input => {
        input.addEventListener('change', actualizarServicios);
    });

    // Se registra una sola vez, fuera de actualizarServicios().
    if (pointsInput) {
        pointsInput.addEventListener('input', actualizarServicios);
        pointsInput.addEventListener('change', actualizarServicios);
    }

    form.addEventListener('submit', event => {

        if (pointsInput && pointsInput.value.trim() === '') {
            pointsInput.value = '0';
            actualizarDescuento(subtotalActual);
        }

        if (!puntosValidos) {
            event.preventDefault();
            if (pointsInput) {
                pointsInput.focus();
            }
            if (feedback) {
                feedback.textContent = 'Revisa la cantidad de puntos antes de continuar.';
            }
            return;
        }

        const selectedPet = form.querySelector('input[name="mascotaId"]:checked');

        if (!selectedPet) {
            event.preventDefault();
            if (feedback) {
                feedback.textContent = 'Selecciona la mascota para la que deseas reservar.';
            }
            if (petInputs.length > 0) {
                petInputs[0].focus();
            }
            return;
        }

        const selectedServices = form.querySelectorAll('.js-reservation-service:checked');

        if (selectedServices.length === 0) {
            event.preventDefault();
            if (feedback) {
                feedback.textContent = 'Selecciona al menos un servicio para continuar.';
            }
            if (serviceInputs.length > 0) {
                serviceInputs[0].focus();
            }
            return;
        }

        if (feedback) {
            feedback.textContent = 'Estamos registrando tu reserva. Por favor, no cierres esta página.';
        }

        if (submitButton) {
            submitButton.disabled = true;
            submitButton.innerHTML = `
                <span>Registrando tu cita...</span>
                <i class="ri-loader-4-line" aria-hidden="true"></i>
            `;
        }
    });

    actualizarMascota();
    actualizarServicios();
});