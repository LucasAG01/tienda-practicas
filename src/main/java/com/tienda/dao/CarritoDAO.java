
package com.tienda.dao;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.result.UpdateResult;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Updates.*;

public class CarritoDAO {

    private MongoCollection<Document> coleccionClientes;

    public CarritoDAO(MongoDatabase db) {
        this.coleccionClientes = db.getCollection("clientes");
    }

    public void agregarProducto(ObjectId clienteId, int prodId,
                                String nombre, double precio, int cantidad) {

        if (cantidad <= 0) {
            System.out.println("La cantidad debe ser mayor que cero");
            return;
        }

        Document nuevoItem = new Document("producto_id", prodId)
                .append("nombre", nombre)
                .append("cantidad", cantidad)
                .append("precio_unitario", precio);

        coleccionClientes.updateOne(
                eq("_id", clienteId),
                push("carrito", nuevoItem)
        );
    }




    public void mostrarCarrito(ObjectId clienteId) {

        Document cliente = coleccionClientes
                .find(eq("_id", clienteId))
                .first();

        if (cliente == null) {
            System.out.println("Cliente no encontrado");
            return;
        }

        List<Document> carrito = cliente.getList("carrito", Document.class);

        if (carrito == null || carrito.isEmpty()) {
            System.out.println("El carrito está vacío");
            return;
        }

        double total = 0;

        System.out.println("===== TU CARRITO =====");

        for (Document producto : carrito) {

            String nombre = producto.getString("nombre");
            int cantidad = ((Number) producto.get("cantidad")).intValue();
            double precio = ((Number) producto.get("precio_unitario")).doubleValue();

            double subtotal = cantidad * precio;
            total += subtotal;

            System.out.println("Producto: " + nombre);
            System.out.println("Cantidad: " + cantidad);
            System.out.println("Precio: " + precio + " €");
            System.out.println("Subtotal: " + subtotal + " €");
            System.out.println("----------------------");
        }

        System.out.printf("TOTAL: %.2f €%n", total);
    }


    public void mostrarPedidos(ObjectId clienteId) {

        // Buscar al cliente
        Document cliente = coleccionClientes
                .find(eq("_id", clienteId))
                .first();

        if (cliente == null) {
            System.out.println("Cliente no encontrado");
            return;
        }

        // Obtener sus pedidos
        List<Document> pedidos = cliente.getList("pedidos", Document.class);

        if (pedidos == null || pedidos.isEmpty()) {
            System.out.println("Este cliente no tiene pedidos");
            return;
        }

        System.out.println("===== MIS PEDIDOS =====");

        for (Document pedido : pedidos) {

            System.out.println("ID: " + pedido.get("pedido_id"));
            System.out.println("Fecha: " + pedido.get("fecha_pedido"));

            Number total = (Number) pedido.get("total");
            System.out.printf("Total: %.2f €%n", total.doubleValue());

            List<Document> productos =
                    pedido.getList("productos", Document.class);

            if (productos != null) {
                for (Document producto : productos) {

                    String nombre = producto.getString("nombre");
                    int cantidad = ((Number) producto.get("cantidad")).intValue();

                    System.out.println("- " + nombre + " x" + cantidad);
                }
            }

            System.out.println("----------------------");
        }
    }


    public void pagarCarrito(ObjectId clienteId) {

        // 1. Buscar al cliente
        Document cliente = coleccionClientes
                .find(eq("_id", clienteId))
                .first();

        if (cliente == null) {
            System.out.println("Cliente no encontrado");
            return;
        }

        // 2. Obtener su carrito
        List<Document> carrito =
                cliente.getList("carrito", Document.class);

        if (carrito == null || carrito.isEmpty()) {
            System.out.println("El carrito está vacío");
            return;
        }

        // 3. Calcular el total
        double total = 0;

        for (Document producto : carrito) {

            Number cantidad = (Number) producto.get("cantidad");
            Number precio = (Number) producto.get("precio_unitario");

            total += cantidad.intValue() * precio.doubleValue();
        }

        // Copiar los productos para el pedido
        List<Document> productosPedido = new ArrayList<>();

        for (Document producto : carrito) {
            productosPedido.add(new Document(producto));
        }

        // 4. Crear el pedido
        Document pedido = new Document("pedido_id", new ObjectId())
                .append("productos", productosPedido)
                .append("total", Math.round(total * 100.0) / 100.0)
                .append("fecha_pedido", new Date());

        // 5. Guardar pedido y vaciar carrito
        UpdateResult resultado = coleccionClientes.updateOne(
                eq("_id", clienteId),
                combine(
                        push("pedidos", pedido),
                        set("carrito", new ArrayList<Document>())
                )
        );

        if (resultado.getModifiedCount() > 0) {
            System.out.printf("Pedido realizado. Total: %.2f €%n", total);
        } else {
            System.out.println("No se pudo realizar el pedido");
        }
    }



}
