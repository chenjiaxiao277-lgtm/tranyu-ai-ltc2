package com.tranyu.ltc.metadata.definition.web;

import com.tranyu.ltc.foundation.api.ApiResponse;
import com.tranyu.ltc.foundation.security.TenantPrincipal;
import com.tranyu.ltc.metadata.definition.MetadataDefinitionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ltc/v1.0/metadata/models")
public class MetadataController {
    private final MetadataDefinitionService service;

    public MetadataController(MetadataDefinitionService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('metadata:model:read')")
    public ApiResponse<?> models(@RequestParam(required = false) String keyword,
                                 @RequestParam(required = false) String status,
                                 @RequestParam(defaultValue = "1") int page,
                                 @RequestParam(defaultValue = "20") int pageSize,
                                 HttpServletRequest request) {
        return ApiResponse.success(service.findModels(keyword, status, page, pageSize), requestId(request));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('metadata:model:write')")
    public ApiResponse<?> createModel(@Valid @RequestBody CreateMetadataModelRequest body,
                                      Authentication authentication,
                                      HttpServletRequest request) {
        return ApiResponse.success(service.createModel(body, principal(authentication).userId()), requestId(request));
    }

    @GetMapping("/{modelId}")
    @PreAuthorize("hasAuthority('metadata:model:read')")
    public ApiResponse<?> model(@PathVariable long modelId, HttpServletRequest request) {
        return ApiResponse.success(service.getModel(modelId), requestId(request));
    }

    @GetMapping("/{modelId}/versions/{versionId}")
    @PreAuthorize("hasAuthority('metadata:model:read')")
    public ApiResponse<?> modelVersion(@PathVariable long modelId, @PathVariable long versionId,
                                       HttpServletRequest request) {
        return ApiResponse.success(service.getModelVersion(modelId, versionId), requestId(request));
    }

    @PostMapping("/{modelId}/versions/{versionId}/fields")
    @PreAuthorize("hasAuthority('metadata:model:write')")
    public ApiResponse<?> addField(@PathVariable long modelId, @PathVariable long versionId,
                                   @Valid @RequestBody SaveMetadataFieldRequest body,
                                   Authentication authentication,
                                   HttpServletRequest request) {
        return ApiResponse.success(service.addField(modelId, versionId, body,
                principal(authentication).userId()), requestId(request));
    }

    @PutMapping("/{modelId}/versions/{versionId}/fields/{fieldId}")
    @PreAuthorize("hasAuthority('metadata:model:write')")
    public ApiResponse<?> updateField(@PathVariable long modelId, @PathVariable long versionId,
                                      @PathVariable long fieldId,
                                      @Valid @RequestBody SaveMetadataFieldRequest body,
                                      Authentication authentication,
                                      HttpServletRequest request) {
        return ApiResponse.success(service.updateField(modelId, versionId, fieldId, body,
                principal(authentication).userId()), requestId(request));
    }

    @PostMapping("/{modelId}/versions/{versionId}/relations")
    @PreAuthorize("hasAuthority('metadata:model:write')")
    public ApiResponse<?> addRelation(@PathVariable long modelId, @PathVariable long versionId,
                                      @Valid @RequestBody SaveMetadataRelationRequest body,
                                      Authentication authentication, HttpServletRequest request) {
        return ApiResponse.success(service.addRelation(modelId, versionId, body,
                principal(authentication).userId()), requestId(request));
    }

    @PutMapping("/{modelId}/versions/{versionId}/relations/{relationId}")
    @PreAuthorize("hasAuthority('metadata:model:write')")
    public ApiResponse<?> updateRelation(@PathVariable long modelId, @PathVariable long versionId,
                                         @PathVariable long relationId,
                                         @Valid @RequestBody SaveMetadataRelationRequest body,
                                         Authentication authentication, HttpServletRequest request) {
        return ApiResponse.success(service.updateRelation(modelId, versionId, relationId, body,
                principal(authentication).userId()), requestId(request));
    }

    @GetMapping("/{modelId}/versions/{versionId}/relations/{relationId}/impact")
    @PreAuthorize("hasAuthority('metadata:model:read')")
    public ApiResponse<?> relationImpact(@PathVariable long modelId, @PathVariable long versionId,
                                         @PathVariable long relationId, HttpServletRequest request) {
        return ApiResponse.success(service.relationImpact(modelId, versionId, relationId), requestId(request));
    }

    @DeleteMapping("/{modelId}/versions/{versionId}/relations/{relationId}")
    @PreAuthorize("hasAuthority('metadata:model:write')")
    public ApiResponse<?> deleteRelation(@PathVariable long modelId, @PathVariable long versionId,
                                         @PathVariable long relationId, Authentication authentication,
                                         HttpServletRequest request) {
        service.deleteRelation(modelId, versionId, relationId, principal(authentication).userId());
        return ApiResponse.success(null, requestId(request));
    }

    @PostMapping("/{modelId}/versions/{versionId}/validation")
    @PreAuthorize("hasAuthority('metadata:version:validate')")
    public ApiResponse<?> validate(@PathVariable long modelId, @PathVariable long versionId,
                                   HttpServletRequest request) {
        return ApiResponse.success(service.validate(modelId, versionId), requestId(request));
    }

    private TenantPrincipal principal(Authentication authentication) {
        return (TenantPrincipal) authentication.getPrincipal();
    }

    private String requestId(HttpServletRequest request) {
        return String.valueOf(request.getAttribute("requestId"));
    }
}
