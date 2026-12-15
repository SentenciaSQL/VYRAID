import 'package:dio/dio.dart';
import 'session.dart';

class ApiClient {
  ApiClient(this.session)
      : dio = Dio(
          BaseOptions(
            baseUrl: const String.fromEnvironment(
              'API_BASE',
              defaultValue: 'http://127.0.0.1:8080/api/v1',
            ),
            connectTimeout: const Duration(seconds: 12),
            receiveTimeout: const Duration(seconds: 20),
          ),
        ) {
    dio.interceptors.add(InterceptorsWrapper(
      onRequest: (options, handler) {
        final token = session.accessToken;
        if (token != null) {
          options.headers['Authorization'] = 'Bearer $token';
        }
        handler.next(options);
      },
      onError: (error, handler) {
        final message = error.response?.data is Map
            ? (error.response?.data['message']?.toString() ?? error.message)
            : error.message;
        handler.reject(DioException(
          requestOptions: error.requestOptions,
          response: error.response,
          type: error.type,
          error: message,
          message: message,
        ));
      },
    ));
  }

  final Session session;
  final Dio dio;

  Future<T> get<T>(String path, {Map<String, dynamic>? query}) async {
    final res = await dio.get(path, queryParameters: query);
    return res.data as T;
  }

  Future<T> post<T>(String path, [dynamic body]) async {
    final res = await dio.post(path, data: body ?? {});
    return res.data as T;
  }

  Future<void> delete(String path) async {
    await dio.delete(path);
  }
}
