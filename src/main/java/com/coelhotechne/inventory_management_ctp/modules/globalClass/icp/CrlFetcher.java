package com.coelhotechne.inventory_management_ctp.modules.globalClass.icp;

import java.io.IOException;
import java.net.URI;

//Baixa uma LCR (bytes DER ou PEM). Separado para os testes servirem LCRs sem rede
public interface CrlFetcher {
    byte[] fetch(URI uri) throws IOException;
}
