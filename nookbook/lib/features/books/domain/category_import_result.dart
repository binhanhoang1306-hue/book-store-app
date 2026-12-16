class CategoryImportResult {
  const CategoryImportResult({
    required this.categoryName,
    required this.addedCount,
    required this.totalCount,
  });

  final String categoryName;
  final int addedCount;
  final int totalCount;

  factory CategoryImportResult.fromJson(Map<String, dynamic> json) =>
      CategoryImportResult(
        categoryName: json['categoryName'] as String? ?? '',
        addedCount: (json['addedCount'] as num).toInt(),
        totalCount: (json['totalCount'] as num).toInt(),
      );
}
