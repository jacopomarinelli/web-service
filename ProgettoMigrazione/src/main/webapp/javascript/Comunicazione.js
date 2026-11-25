class Comunicazione {

    url = "http://localhost:8080/ProgettoMigrazione/migrate";

    async recuperaJHleggero() {
        const valore = await fetch(this.url + "?tipo=leggero");
        const messaggio = await valore.json();
        return messaggio;
    }

    async recuperaJH() {
        const valore = await fetch(this.url + "?tipo=completo");
        const messaggio = await valore.json();
        return messaggio;
    }

    avvia() {
        fetch(this.url, {
            method: "POST",
            headers: { "Content-Type": "text/plain" },
            body: "AVVIA"
        });
    }
}