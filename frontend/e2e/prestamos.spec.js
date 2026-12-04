import { test, expect} from '@playwright/test';
import { devolverPrestamosDe} from "./apoyo.js";

test.afterEach( async ({request}) => {
    await devolverPrestamosDe(request, 'Daniela Ospina')
    }
)

test('prestar un libro', async ({ page}) =>{
    await page.goto('/')
    await page.getByLabel('Estudiante', {exact: true}).selectOption({ label: 'Daniela Ospina' })
    await page.getByLabel('Libro',{exact: true}).selectOption({ label: 'El túnel' })
    await page.getByLabel('Fecha del préstamo').fill('2026-12-01')
    await page.getByRole('button', { name: 'Prestar' }).click()

    await expect(page.getByRole('status')).toHaveText(
        'Préstamo registrado: El túnel para Daniela Ospina. Fecha límite: 2026-12-08' )
    await expect(page.getByTestId('prestamos-activos')).toContainText('Daniela Ospina')
})