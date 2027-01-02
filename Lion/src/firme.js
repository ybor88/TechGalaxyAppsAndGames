// LION – firme della libreria di base scritta in codice nativo (il resto della libreria è in lib/*.lion). © Roberto Di Flumeri
// srv = disponibile solo sul server (o da riga di comando); web = solo nelle pagine.
export const MODULI = {
  Math: { f: `double sqrt(double x); double pow(double a, double b); double abs(double x); int iabs(int x); double min(double a, double b); double max(double a, double b); int imin(int a, int b); int imax(int a, int b);
    int floor(double x); int ceil(double x); int round(double x); double roundTo(double x, int digits); double sin(double x); double cos(double x); double tan(double x); double atan2(double y, double x); double asin(double x); double acos(double x); double log(double x); double log10(double x); double exp(double x); double hypot(double a, double b); int sign(double x)`, c: { PI: ['double', Math.PI], E: ['double', Math.E] } },
  Random: { f: 'double next(); int range(int from, int to); bool chance(double probability); string id(int length = 12)' },
  Time: { f: 'int now(); string date(int ms = -1); string clock(int ms = -1); string iso(int ms = -1); int parse(string iso); int year(int ms = -1); int month(int ms = -1); int day(int ms = -1); int weekday(int ms = -1); int hour(int ms = -1); int minute(int ms = -1)' },
  Json: { f: 'string stringify(any value, bool pretty = false); any read(string text); T parse<T>(string text, Class<T> type); List<T> parseList<T>(string text, Class<T> type)' },
  Http: { f: 'any get(string url); string getText(string url); any post(string url, any body); any request(string method, string url, any body, Map<string, string> headers)' },
  System: { f: 'void error(any value); string env(string name, string other = ""); List<string> args(); void exit(int code = 0); string platform()' },
  Console: { f: 'string read(string prompt = ""); void write(any value); void clear()' },
  Files: { srv: true, f: 'string read(string path); void write(string path, string text); void append(string path, string text); bool exists(string path); void delete(string path); List<string> list(string path = "."); void mkdir(string path)' },
  Crypto: { srv: true, f: 'string sha256(string text); string hashPassword(string password); bool checkPassword(string password, string hash); string token(int bytes = 24)' },
  Server: { lib: 'lion.service', srv: true, f: 'void start(int port = 8080); void stop(); void host(string address); void staticFiles(string folder)' },
  Cluster: { lib: 'lion.service', srv: true, f: 'void start(int port = 8080)' },
  Events: { lib: 'lion.service', srv: true, f: 'void publish(string topic, any data)' },
  Request: { lib: 'lion.service', srv: true, f: 'string header(string name); string method(); string path(); string query(string name)' },
  Store: { lib: 'lion.db', srv: true, f: 'void save(string name, any value); any load(string name); List<T> loadList<T>(string name, Class<T> type); bool exists(string name); void delete(string name)' },
  Db: { lib: 'lion.db', srv: true, f: 'void open(string path); List<Map<string, any>> query(string sql, List<any> values = null); List<T> queryAs<T>(string sql, List<any> values, Class<T> type); int execute(string sql, List<any> values = null); void close()' },
  Nav: { lib: 'lion.ui', web: true, f: 'void go(string path); void back(); string param(string name); string path()' },
  Browser: { lib: 'lion.ui', web: true, f: 'void toast(string text); void title(string text); void theme(string name); void save(string key, string value); string load(string key); int width(); int height(); void refresh(); void download(string name, string text); void color(string accent); bool key(string name)' },
};
export const FUNZIONI = 'void print(any value = ""); void sleep(int ms); int int_(any value); List<int> range(int from, int to, int step = 1); List<T> parallel<T>(List<() -> T> jobs); void assert(bool ok, string message = "assert fallita"); string typeOf(any value)';
export const METODI = {
  string: 'int length(); string upper(); string lower(); string trim(); bool contains(string s); bool startsWith(string s); bool endsWith(string s); int indexOf(string s, int from = 0); int lastIndexOf(string s); string sub(int from, int to = -1); string replace(string a, string b); List<string> split(string sep); string repeat(int n); string padLeft(int n, string c = " "); string padRight(int n, string c = " "); int code(int i = 0); int toInt(); double toDouble(); bool isNumber(); bool isEmpty(); string reverse(); List<string> chars(); bool matches(string regex); string capitalize()',
  int: 'double toDouble(); string format(int decimals = 0); string hex(); string char()',
  double: 'int toInt(); string format(int decimals = 2)',
  bool: '',
  List: 'int size(); void add(T x); void addAll(List<T> l); void insert(int i, T x); T get(int i); void set(int i, T x); T removeAt(int i); bool remove(T x); void clear(); bool contains(T x); int indexOf(T x); bool isEmpty(); T first(); T last(); T pop(); List<T> slice(int from, int to = -1); List<T> reversed(); string join(string sep = ", "); List<T> sorted(); List<T> copy(); void swap(int a, int b); List<T> shuffled()',
  Map: 'int size(); V get(K k); V getOr(K k, V other); void put(K k, V v); bool has(K k); V remove(K k); void clear(); bool isEmpty(); List<K> keys(); List<V> values(); Map<K, V> copy(); void putAll(Map<K, V> m)',
  enum: 'string name(); int index()',
};
