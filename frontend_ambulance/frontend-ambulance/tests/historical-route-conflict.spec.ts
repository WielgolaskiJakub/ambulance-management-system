import { expect, test } from "@playwright/test";

test.use({ baseURL: "http://localhost:5174" });

test("po konflikcie nowy zapis czyści formularz bez drugiego POST-a", async ({ page }) => {
    const password = process.env.E2E_MANAGER_PASSWORD;
    const departureDate = process.env.E2E_DEPARTURE_DATE;

    if (!password || !departureDate) {
        throw new Error("Ustaw E2E_MANAGER_PASSWORD i E2E_DEPARTURE_DATE.");
    }

    let saveRequests = 0;

    await page.route("**/api/v1/recovery/routes", async (route) => {
        if (route.request().method() !== "POST") {
            await route.continue();
            return;
        }

        saveRequests++;
        await route.fulfill({
            status: 409,
            json: { code: "SUBMISSION_ID_CONFLICT" },
        });
    });

    await page.goto("/login");
    await page.locator('form input:not([type="password"])').fill("manager");
    await page.locator('input[type="password"]').fill(password);
    await page.getByRole("button", {name: "Zaloguj"}).click();
    await expect(page).not.toHaveURL(/\/login\/?$/);

    await page.goto("/recovery/routes/history");
    await page.getByLabel("Dzień wyjazdu").fill(departureDate);

    const shift = page.getByRole("combobox", {name: "Dyżur", exact:true});
    await shift.selectOption({ index: 1 });

    const field = (name: string) => page.locator(`[name="${name}"]`);

    await field("actualDestinationAddress").fill("Poradnia testowa");
      await field("startedAt").fill(`${departureDate}T19:00`);
    await field("finishedAt").fill(`${departureDate}T20:00`);
    await field("startOdometerKm").fill("100000");
    await field("finishOdometerKm").fill("100012");

    await field("orders.1.orderMode").selectOption("paper");
    await field("orders.1.paperOrderNumber").fill("AW-PLAYWRIGHT");
    await field("orders.1.orderType").selectOption("CONSULTATION");
    await field("orders.1.source").selectOption("WARD");
    await field("orders.1.priority").selectOption("MEDIUM");
    await field("orders.1.destinationAddress").fill("Poradnia testowa");
    await field("orders.1.action").selectOption("COMPLETE");

    await page.getByRole("button", {name: "Zapisz wyjazd"}).click();

    const restart = page.getByRole("button", {name: "Rozpocznij nowy zapis"});
    await expect(restart).toBeVisible();
    await expect(field("finishOdometerKm")).toBeDisabled();
    expect(saveRequests).toBe(1);

    await restart.click();

    await expect(page).toHaveURL(/\/recovery\/routes\/history$/);
    await expect(shift).toBeEnabled();
    await expect(shift).toHaveValue("");
    await expect(field("finishOdometerKm")).toHaveCount(0);

    //po ponownym wyborze dyzuru formularz ma zacząć się od pustych pól.
    await shift.selectOption({ index: 1 });
    await expect(field("finishOdometerKm")).toHaveValue("");
    expect(saveRequests).toBe(1);

});
