package com.DecodEat.global.util;

import com.DecodEat.domain.products.dto.response.AnalysisResponseDto;
import com.DecodEat.domain.products.dto.response.ProductDetailDto;
import com.DecodEat.domain.products.entity.ProductNutrition;
import com.DecodEat.domain.report.dto.request.ProductNutritionUpdateRequestDto;
import com.DecodEat.domain.report.dto.response.ReportResponseDto;
import com.DecodEat.domain.report.entity.NutritionReport;
import lombok.extern.slf4j.Slf4j;

/**
 * 영양 정보 매핑을 위한 유틸리티 클래스
 * 중복된 영양소 필드 매핑 로직을 제거하고 일관성을 유지합니다.
 */
@Slf4j
public class NutritionMapper {

    private NutritionMapper() {
        // 유틸리티 클래스는 인스턴스화 방지
    }

    /**
     * AnalysisResponseDto에서 ProductNutrition 엔티티를 빌드합니다.
     */
    public static ProductNutrition.ProductNutritionBuilder mapToProductNutrition(
            AnalysisResponseDto.NutritionInfo nutritionInfo) {

        return ProductNutrition.builder()
                .calcium(parseDouble(nutritionInfo.getCalcium()))
                .carbohydrate(parseDouble(nutritionInfo.getCarbohydrate()))
                .cholesterol(parseDouble(nutritionInfo.getCholesterol()))
                .dietaryFiber(parseDouble(nutritionInfo.getDietary_fiber()))
                .energy(parseDouble(nutritionInfo.getEnergy()))
                .fat(parseDouble(nutritionInfo.getFat()))
                .protein(parseDouble(nutritionInfo.getProtein()))
                .satFat(parseDouble(nutritionInfo.getSat_fat()))
                .sodium(parseDouble(nutritionInfo.getSodium()))
                .sugar(parseDouble(nutritionInfo.getSugar()))
                .transFat(parseDouble(nutritionInfo.getTrans_fat()));
    }

    /**
     * ProductNutritionUpdateRequestDto에서 NutritionReport 빌더에 영양소 필드를 설정합니다.
     */
    public static NutritionReport.NutritionReportBuilder applyNutritionFields(
            NutritionReport.NutritionReportBuilder builder,
            ProductNutritionUpdateRequestDto requestDto) {

        return builder
                .calcium(requestDto.getCalcium())
                .carbohydrate(requestDto.getCarbohydrate())
                .cholesterol(requestDto.getCholesterol())
                .dietaryFiber(requestDto.getDietaryFiber())
                .energy(requestDto.getEnergy())
                .fat(requestDto.getFat())
                .protein(requestDto.getProtein())
                .satFat(requestDto.getSatFat())
                .sodium(requestDto.getSodium())
                .sugar(requestDto.getSugar())
                .transFat(requestDto.getTransFat());
    }

    /**
     * ProductNutrition에서 ProductDetailDto 빌더에 영양소 필드를 설정합니다.
     */
    public static ProductDetailDto.ProductDetailDtoBuilder applyNutritionFields(
            ProductDetailDto.ProductDetailDtoBuilder builder,
            ProductNutrition nutrition) {

        return builder
                .calcium(nutrition.getCalcium())
                .carbohydrate(nutrition.getCarbohydrate())
                .cholesterol(nutrition.getCholesterol())
                .dietaryFiber(nutrition.getDietaryFiber())
                .energy(nutrition.getEnergy())
                .fat(nutrition.getFat())
                .protein(nutrition.getProtein())
                .satFat(nutrition.getSatFat())
                .sodium(nutrition.getSodium())
                .sugar(nutrition.getSugar())
                .transFat(nutrition.getTransFat());
    }

    /**
     * ProductNutrition에서 ProductNutritionInfoDTO 빌더에 영양소 필드를 설정합니다.
     */
    public static ReportResponseDto.ProductNutritionInfoDTO.ProductNutritionInfoDTOBuilder applyNutritionFields(
            ReportResponseDto.ProductNutritionInfoDTO.ProductNutritionInfoDTOBuilder builder,
            ProductNutrition nutrition) {

        return builder
                .calcium(nutrition.getCalcium())
                .carbohydrate(nutrition.getCarbohydrate())
                .cholesterol(nutrition.getCholesterol())
                .dietaryFiber(nutrition.getDietaryFiber())
                .energy(nutrition.getEnergy())
                .fat(nutrition.getFat())
                .protein(nutrition.getProtein())
                .satFat(nutrition.getSatFat())
                .sodium(nutrition.getSodium())
                .sugar(nutrition.getSugar())
                .transFat(nutrition.getTransFat());
    }

    /**
     * NutritionReport에서 ReportedNutritionInfo 빌더에 영양소 필드를 설정합니다.
     */
    public static ReportResponseDto.ReportedNutritionInfo.ReportedNutritionInfoBuilder applyNutritionFields(
            ReportResponseDto.ReportedNutritionInfo.ReportedNutritionInfoBuilder builder,
            NutritionReport report) {

        return builder
                .calcium(report.getCalcium())
                .carbohydrate(report.getCarbohydrate())
                .cholesterol(report.getCholesterol())
                .dietaryFiber(report.getDietaryFiber())
                .energy(report.getEnergy())
                .fat(report.getFat())
                .protein(report.getProtein())
                .satFat(report.getSatFat())
                .sodium(report.getSodium())
                .sugar(report.getSugar())
                .transFat(report.getTransFat());
    }

    /**
     * 문자열을 Double로 파싱합니다. (숫자가 아닌 문자 제거)
     */
    public static Double parseDouble(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            // 숫자가 아닌 문자 제거 (단위 등)
            String cleanValue = value.replaceAll("[^0-9.]", "");
            return cleanValue.isEmpty() ? null : Double.parseDouble(cleanValue);
        } catch (NumberFormatException e) {
            log.warn("Failed to parse double value: {}", value);
            return null;
        }
    }
}
