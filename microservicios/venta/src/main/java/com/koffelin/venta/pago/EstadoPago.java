package com.koffelin.venta.pago;

public enum EstadoPago {
    /** Se creó el cobro y falta que la persona pague. */
    INICIADO,
    PAGADO,
    /** El banco no lo aprobó. */
    RECHAZADO,
    /** La persona lo dejó sin terminar, o no se pudo iniciar. */
    ANULADO,
    VENCIDO,
    /** Hay dinero que devolver. Se reintenta hasta lograrlo. */
    POR_DEVOLVER,
    DEVUELTO
}
