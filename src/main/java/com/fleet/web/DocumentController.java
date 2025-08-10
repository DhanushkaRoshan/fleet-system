package com.fleet.web;

import com.fleet.domain.DocumentFile;
import com.fleet.service.DocumentService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping("/{id}")
    @ResponseBody
    public ResponseEntity<byte[]> download(@PathVariable Long id) {
        DocumentFile document = documentService.get(id);
        MediaType type = document.getContentType() == null
                ? MediaType.APPLICATION_OCTET_STREAM
                : MediaType.parseMediaType(document.getContentType());
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(document.getFileName()).build().toString())
                .body(document.getData());
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id,
                         @RequestHeader(value = "Referer", required = false) String referer,
                         RedirectAttributes flash) {
        documentService.delete(id);
        flash.addFlashAttribute("successMessage", "Document removed");
        return "redirect:" + (referer == null ? "/" : referer);
    }
}
