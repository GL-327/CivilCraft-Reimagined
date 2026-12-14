import sys
sys.path.insert(0, '.')
import grounds
from lib import summary
names = sys.argv[1:] or ['forecourt', 'office', 'arcade', 'gatehouse', 'boundary', 'corner_post', 'road', 'garden']
for n in names:
    cv = getattr(grounds, n)()
    swaps = cv.break_runs()
    cv.write()
    print(summary(cv.name), '| swaps', swaps)
