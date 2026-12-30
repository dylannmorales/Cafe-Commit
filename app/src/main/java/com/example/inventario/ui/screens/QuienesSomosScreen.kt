package com.example.inventario.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.inventario.R
import com.example.inventario.ui.components.BarraSuperior
import com.example.inventario.ui.components.BottomNavigationBar
import com.example.inventario.ui.components.LogoConNombre
import com.example.inventario.ui.components.coloresTarjeta

@Composable
fun QuienesSomosScreen(navController: NavController) {
    Scaffold(
        topBar = { BarraSuperior("Quiénes somos") },
        bottomBar = { BottomNavigationBar(navController) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LogoConNombre(size = 110)
                Text(
                    "Código + Café = Innovación",
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Seccion("Nuestra historia") {
                Parrafo("Café Commit nació de la mezcla perfecta entre código y cafeína. Inspirada en Kotlin, esta app une el mundo del café y el té con el espíritu innovador de la programación.")
                Parrafo("Más que una cafetería digital, es un lugar donde las ideas se compilan con aroma y sabor.")
                Parrafo("Porque cada línea de código merece una buena taza.")
            }

            Seccion("Nuestro equipo") {
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Rol("Desarrollo", R.drawable.ic_codigo, Modifier.weight(1f))
                    Rol("Barista", R.drawable.ic_taza, Modifier.weight(1f))
                    Rol("Pastelería", R.drawable.ic_pastel, Modifier.weight(1f))
                }
                Parrafo("Desarrolladores apasionados por el café y baristas que entienden de código. Juntos unimos la tecnología con la tradición cafetera.")
            }

            Seccion("Contáctanos") {
                Contacto(Icons.Default.Email, "contacto@example.com")
                Contacto(Icons.Default.Phone, "+56 9 1234 5678")
            }
        }
    }
}

@Composable
private fun Seccion(titulo: String, contenido: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), colors = coloresTarjeta()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(titulo, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            contenido()
        }
    }
}

@Composable
private fun Parrafo(texto: String) {
    Text(texto, fontSize = 15.sp, lineHeight = 22.sp)
}

@Composable
private fun Rol(nombre: String, @DrawableRes icono: Int, modifier: Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier.size(64.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(icono),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(32.dp)
            )
        }
        Text(nombre, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun Contacto(icono: ImageVector, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(texto, fontSize = 15.sp)
    }
}
