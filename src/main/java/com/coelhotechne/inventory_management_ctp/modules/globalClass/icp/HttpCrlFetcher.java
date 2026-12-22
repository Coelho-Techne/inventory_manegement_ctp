package com.coelhotechne.inventory_management_ctp.modules.globalClass.icp;

import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

//Download de LCR por HTTP/HTTPS, com tempo e tamanho limitados. So e chamado para certificados cuja cadeia ate
//a ICP-Brasil ja foi conferida, entao o endereco vem de uma AC credenciada (nao de quem enviou o arquivo)
@Component
public class HttpCrlFetcher implements CrlFetcher {
    private final HttpClient client;
    private final IcpBrasilProperties.Crl properties;

    public HttpCrlFetcher(IcpBrasilProperties properties) {
        this.properties = properties.crl();
        this.client = HttpClient.newBuilder()
                .connectTimeout(this.properties.connectTimeout())
                //NORMAL nao segue redirecionamento de https para http
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    @Override
    public byte[] fetch(URI uri) throws IOException {
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase();
        if (!scheme.equals("http") && !scheme.equals("https")) {
            throw new IOException("Unsupported CRL address scheme: " + uri.getScheme());
        }
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(properties.readTimeout()).GET().build();
        HttpResponse<InputStream> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while downloading " + uri, e);
        }
        try (InputStream in = response.body()) {
            if (response.statusCode() != 200) {
                throw new IOException("HTTP " + response.statusCode() + " downloading " + uri);
            }
            long max = properties.maxSize().toBytes();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[64 * 1024];
            for (int n; (n = in.read(buffer)) != -1; ) {
                if (out.size() + n > max) {
                    throw new IOException("CRL larger than " + properties.maxSize() + ": " + uri);
                }
                out.write(buffer, 0, n);
            }
            return out.toByteArray();
        }
    }
}
