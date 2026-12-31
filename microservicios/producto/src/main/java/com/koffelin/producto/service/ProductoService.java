package com.koffelin.producto.service;

import com.koffelin.producto.entity.GrupoOpcion;
import com.koffelin.producto.entity.Producto;
import com.koffelin.producto.repository.ProductoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;

@Service
public class ProductoService {
    
    private static final double PRECIO_MAXIMO = 999_999;
    private static final int STOCK_MAXIMO = 99_999;
    
    // 1 Café, 2 Té, 3 Postres, 4 Snacks: las mismas que crea la app
    private static final int CATEGORIAS = 4;
    
    @Autowired
    private ProductoRepository productoRepository;
    
    @Autowired
    private FotoService fotoService;
    
    public Producto registrarProducto(Producto producto) {
        validar(producto);
        exigirNombreLibre(producto.getNombre());
        producto.setListaOpciones(opcionesDe(producto));
        // Con un id recibido, save() reemplazaría un producto que ya existe
        producto.setId(null);
        producto.setImagenUri(fotoService.revisar(producto.getImagenUri()));
        return productoRepository.save(producto);
    }
    
    public List<Producto> obtenerTodosProductos() {
        return productoRepository.findAll();
    }
    
    public List<Producto> obtenerProductosActivos() {
        return productoRepository.findByActivoTrue();
    }
    
    public Optional<Producto> obtenerProductoPorId(Long id) {
        return productoRepository.findById(id);
    }
    
    public List<Producto> obtenerProductosPorCategoria(Integer idCategoria) {
        return productoRepository.findByIdCategoria(idCategoria);
    }
    
    public List<Producto> buscarProductosPorNombre(String nombre) {
        return productoRepository.findByNombreContainingIgnoreCase(nombre);
    }
    
    /** Cambia los datos que edita el administrador. La fecha de registro y si está activo se conservan. */
    @Transactional
    public Producto actualizarProducto(Producto datos) {
        validar(datos);
        Producto producto = existente(datos.getId());
        if (!datos.getNombre().equalsIgnoreCase(producto.getNombre())) {
            exigirNombreLibre(datos.getNombre());
        }
        producto.setNombre(datos.getNombre());
        producto.setDescripcion(datos.getDescripcion());
        producto.setPrecio(datos.getPrecio());
        producto.setIdCategoria(datos.getIdCategoria());
        String fotoAnterior = producto.getImagenUri();
        producto.setImagenUri(fotoService.revisar(datos.getImagenUri()));
        if (!Objects.equals(fotoAnterior, producto.getImagenUri())) {
            fotoService.borrar(fotoAnterior);
        }
        producto.setListaOpciones(opcionesDe(datos));
        if (datos.getStockAnterior() == null) {
            producto.setStock(datos.getStock());
            return productoRepository.save(producto);
        }
        productoRepository.save(producto);
        // La diferencia y no el número escrito: si se vendió algo mientras se editaba, no vuelve al stock
        int cambio = datos.getStock() - datos.getStockAnterior();
        if (cambio != 0 && productoRepository.sumarStock(producto.getId(), cambio) == 0) {
            throw new IllegalArgumentException(
                    "Se vendieron unidades mientras editabas. Vuelve a abrir el producto para ver el stock actual");
        }
        return existente(producto.getId());
    }
    
    /** Por hoy no se vende, aunque quede stock. Mañana vuelve a estar disponible. */
    @Transactional
    public Producto marcarAgotado(Long id, boolean agotado) {
        Producto producto = existente(id);
        producto.marcarAgotado(agotado);
        return productoRepository.save(producto);
    }
    
    @Transactional
    public void eliminarProducto(Long id) {
        Producto producto = existente(id);
        productoRepository.deleteById(id);
        fotoService.borrar(producto.getImagenUri());
    }
    
    /**
     * Descuenta el stock de una compra completa y devuelve los productos en el mismo orden.
     * Si uno no alcanza, no se descuenta ninguno.
     */
    @Transactional
    public List<Producto> descontarStock(List<LineaCompra> lineas) {
        if (lineas == null || lineas.isEmpty()) {
            throw new IllegalArgumentException("La compra debe tener al menos un producto");
        }
        return lineas.stream().map(this::descontar).toList();
    }
    
    /** Deshace un descuento cuando la venta no se pudo guardar. */
    @Transactional
    public void devolverStock(List<LineaCompra> lineas) {
        for (LineaCompra linea : lineas) {
            productoRepository.sumarStock(linea.idProducto(), linea.cantidad());
        }
    }
    
    private Producto descontar(LineaCompra linea) {
        if (linea == null || linea.idProducto() == null || linea.cantidad() == null || linea.cantidad() <= 0) {
            throw new IllegalArgumentException("Cada producto debe tener id y una cantidad mayor que cero");
        }
        int descontados = productoRepository.descontarStock(
                linea.idProducto(), linea.cantidad(), LocalDate.now(Producto.ZONA));
        Producto producto = productoRepository.findById(linea.idProducto())
                .orElseThrow(() -> new SinStockException("Un producto del carrito ya no existe"));
        if (descontados == 0 && producto.isAgotado()) {
            throw new SinStockException(producto.getNombre() + " se agotó por hoy. Quítalo del carrito para continuar");
        }
        if (descontados == 0) {
            throw new SinStockException(
                    "No hay stock suficiente de " + producto.getNombre() + ". Quedan " + producto.getStock());
        }
        return producto;
    }
    
    public Producto actualizarStock(Long id, Integer cantidad) {
        if (cantidad == null) {
            throw new IllegalArgumentException("Falta la cantidad");
        }
        Producto producto = existente(id);
        if (producto.getStock() + cantidad < 0) {
            throw new IllegalArgumentException("El stock no puede quedar bajo cero");
        }
        producto.setStock(producto.getStock() + cantidad);
        return productoRepository.save(producto);
    }
    
    /** La comida no se personaliza, aunque el producto haya sido antes una bebida. */
    private List<GrupoOpcion> opcionesDe(Producto producto) {
        return GrupoOpcion.esBebida(producto.getIdCategoria()) ? producto.getListaOpciones() : List.of();
    }
    
    private Producto existente(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Producto no encontrado"));
    }
    
    /** La app ya revisa el formulario, pero el servidor no puede confiar en eso. */
    private void validar(Producto producto) {
        if (producto.getNombre() != null) {
            producto.setNombre(producto.getNombre().trim());
        }
        String nombre = producto.getNombre();
        exigir(nombre != null && !nombre.isBlank() && nombre.length() <= 100,
                "El nombre es obligatorio y admite hasta 100 caracteres");
        exigir(nombre.chars().anyMatch(Character::isLetter), "El nombre debe tener letras");
        exigir(producto.getDescripcion() == null || producto.getDescripcion().length() <= 500,
                "La descripción admite hasta 500 caracteres");
        exigir(producto.getImagenUri() == null || producto.getImagenUri().length() <= 500,
                "La dirección de la imagen es demasiado larga");
        exigir(producto.getPrecio() != null && producto.getPrecio() > 0 && producto.getPrecio() <= PRECIO_MAXIMO,
                "El precio debe ser mayor que cero y menor que un millón");
        exigir(producto.getStock() != null && producto.getStock() >= 0 && producto.getStock() <= STOCK_MAXIMO,
                "El stock debe estar entre 0 y 99.999");
        exigir(producto.getIdCategoria() != null
                        && producto.getIdCategoria() >= 1 && producto.getIdCategoria() <= CATEGORIAS,
                "La categoría no existe");
    }
    
    private void exigirNombreLibre(String nombre) {
        exigir(!productoRepository.existsByNombreIgnoreCase(nombre), "Ya existe un producto con ese nombre");
    }
    
    private void exigir(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new IllegalArgumentException(mensaje);
        }
    }
}
