package com.springboot.bizconnect.domain.product.controller;

import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.product.dto.create.CreateProductRequestDto;
import com.springboot.bizconnect.domain.product.dto.create.CreateProductResponseDto;
import com.springboot.bizconnect.domain.product.dto.detail.ProductDetailRequestDto;
import com.springboot.bizconnect.domain.product.dto.detail.ProductDetailResponseDto;
import com.springboot.bizconnect.domain.product.dto.image.ProductImageResponseDto;
import com.springboot.bizconnect.domain.product.dto.list.ProductListRequestDto;
import com.springboot.bizconnect.domain.product.dto.list.ProductListResponseDto;
import com.springboot.bizconnect.domain.product.dto.update.UpdateProductRequestDto;
import com.springboot.bizconnect.domain.product.service.ProductService;


import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springframework.http.MediaType;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/product")
@Tag(name = "Product", description = "상품 관련 API")
@RequiredArgsConstructor
public class ProductController {
    private final ProductService productService;

    @PostMapping("/")
    @Operation (summary = "상품 등록", description = "운영 관리자가 상품을 등록합니다. 이미지를 함께 첨부할 수 있습니다.")
    public ResponseEntity<CreateProductResponseDto> createProduct(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @ParameterObject CreateProductRequestDto requestDto,
            @RequestPart(value = "image", required = false) MultipartFile image
    ) {
        CreateProductResponseDto responseDto = productService.createProduct(userDetails, requestDto, image);
        return ResponseEntity.ok(responseDto);
    }
    
    // GET 권장. 기존 클라이언트 호환을 위해 POST도 당분간 허용
    @RequestMapping(value = "/list", method = {RequestMethod.GET, RequestMethod.POST})
    @Operation(summary = "상품 리스트 조회", description = "우리 회사 상품 중 삭제되지 않은 상품을 최신순으로 조회합니다.")
    public ResponseEntity<List<ProductListResponseDto>> getProductList(
    		 @AuthenticationPrincipal CustomUserDetails userDetails,
    		 @ParameterObject ProductListRequestDto requestDto
    ) {
    	List<ProductListResponseDto> responseDto = productService.getProductList(userDetails, requestDto);
    	return ResponseEntity.ok(responseDto);
    }
    
    // GET 권장. 기존 클라이언트 호환을 위해 POST도 당분간 허용
    @RequestMapping(value = "/{productNo}", method = {RequestMethod.GET, RequestMethod.POST})
    @Operation(summary = "상세 상품 조회", description = "상세 상품을 조회합니다. (삭제된 상품 제외)")
    public ResponseEntity<ProductDetailResponseDto> ProductDetail(
    		@ParameterObject ProductDetailRequestDto requestDto
    ) {
    	ProductDetailResponseDto responseDto = productService.ProductDetail(requestDto);
    	return ResponseEntity.ok(responseDto);
    }
    
    @PutMapping("/{productNo}")
    @Operation(summary = "상품 정보 수정", description = "운영·개발관리자가 우리 회사 상품을 수정합니다.")
    public ResponseEntity<ProductDetailResponseDto> updateProduct(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long productNo,
            @RequestBody @jakarta.validation.Valid UpdateProductRequestDto requestDto
    ) {
        return ResponseEntity.ok(productService.updateProduct(userDetails, productNo, requestDto));
    }

    @DeleteMapping("/{productNo}")
    @Operation(summary = "상품 삭제", description = "운영·개발관리자가 우리 회사 상품을 삭제합니다. (soft delete, 주문 이력은 유지)")
    public ResponseEntity<java.util.Map<String, String>> deleteProduct(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long productNo
    ) {
        productService.deleteProduct(userDetails, productNo);
        return ResponseEntity.ok(java.util.Map.of("message", "상품이 삭제되었습니다."));
    }
    
    @PostMapping(value = "/{productNo}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "상품 이미지 업로드", description = "특정 상품의 이미지를 업로드하거나 변경합니다.")
    public ResponseEntity<ProductImageResponseDto> uploadProductImage(
    		@AuthenticationPrincipal CustomUserDetails userDetails,
    		@PathVariable("productNo") Long productNo,
            @RequestPart("image") MultipartFile image) {
        ProductImageResponseDto responseDto = productService.uploadProductImage(userDetails, productNo, image);
        return ResponseEntity.ok(responseDto);
    }

}
